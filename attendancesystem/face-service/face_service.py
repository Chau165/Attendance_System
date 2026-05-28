import io
import asyncio
import logging
import os
import sys
from typing import Any

import cv2
import numpy as np
from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, ImageOps, UnidentifiedImageError

os.environ.setdefault("TF_CPP_MIN_LOG_LEVEL", "2")

for stream in (sys.stdout, sys.stderr):
    if hasattr(stream, "reconfigure"):
        stream.reconfigure(encoding="utf-8", errors="replace")

from deepface import DeepFace  # noqa: E402

app = FastAPI(title="Attendance Face Recognition Service")
logger = logging.getLogger("face_service")

MODEL_NAME = os.getenv("FACE_MODEL_NAME", "Facenet512")
DETECTOR_BACKENDS = [
    backend.strip()
    for backend in os.getenv("FACE_DETECTOR_BACKENDS", "mtcnn,retinaface,opencv").split(",")
    if backend.strip()
]
EXPAND_PERCENTAGE = int(os.getenv("FACE_EXPAND_PERCENTAGE", "30"))
MAX_FACES = int(os.getenv("FACE_MAX_FACES", "5"))
MAX_IMAGE_SIDE = int(os.getenv("FACE_MAX_IMAGE_SIDE", "1600"))
UPSCALE_SMALL_IMAGE_SIDE = int(os.getenv("FACE_UPSCALE_SMALL_IMAGE_SIDE", "1280"))
MIN_HAAR_FACE_SIZE = int(os.getenv("FACE_MIN_HAAR_FACE_SIZE", "40"))
EMBEDDING_CONCURRENCY = max(1, int(os.getenv("FACE_EMBEDDING_CONCURRENCY", "1")))
ALLOW_UNVERIFIED_FALLBACK = os.getenv("FACE_ALLOW_UNVERIFIED_FALLBACK", "false").lower() in {
    "1",
    "true",
    "yes",
}
embedding_semaphore = asyncio.Semaphore(EMBEDDING_CONCURRENCY)


@app.get("/health")
def health():
    return {
        "status": "ok",
        "model": MODEL_NAME,
        "detector_backends": DETECTOR_BACKENDS,
        "expand_percentage": EXPAND_PERCENTAGE,
        "allow_unverified_fallback": ALLOW_UNVERIFIED_FALLBACK,
    }


@app.post("/faces/embedding")
async def create_embedding(file: UploadFile = File(...)):
    if not file.content_type or not file.content_type.startswith("image/"):
        raise HTTPException(status_code=400, detail="File phai la anh")

    image_bytes = await file.read()
    if not image_bytes:
        raise HTTPException(status_code=400, detail="File anh khong duoc rong")

    try:
        async with embedding_semaphore:
            result, metadata = await asyncio.to_thread(create_embedding_from_bytes, image_bytes)
        embedding = result.get("embedding")

        if not isinstance(embedding, list) or not embedding:
            raise HTTPException(status_code=400, detail="Khong tao duoc vector khuon mat")

        return {
            "model": MODEL_NAME,
            "dimension": len(embedding),
            "embedding": embedding,
            "detectorBackend": metadata["detector_backend"],
            "imageVariant": metadata["image_variant"],
            "faceConfidence": result.get("face_confidence"),
            "facialArea": result.get("facial_area"),
        }
    except HTTPException:
        raise
    except Exception as exception:
        logger.exception("Unexpected error while creating face embedding")
        raise HTTPException(
            status_code=500,
            detail="Face service gap loi khi tao vector khuon mat",
        ) from exception


def create_embedding_from_bytes(image_bytes: bytes) -> tuple[dict[str, Any], dict[str, str]]:
    image = decode_image(image_bytes)
    candidates = build_image_candidates(image)
    return create_representative_embedding(candidates)


def decode_image(image_bytes: bytes) -> np.ndarray:
    try:
        pil_image = Image.open(io.BytesIO(image_bytes))
        pil_image = ImageOps.exif_transpose(pil_image).convert("RGB")
    except UnidentifiedImageError as exception:
        raise HTTPException(status_code=400, detail="File upload khong phai anh hop le") from exception

    rgb = np.array(pil_image)
    return cv2.cvtColor(rgb, cv2.COLOR_RGB2BGR)


def build_image_candidates(image: np.ndarray) -> list[tuple[str, np.ndarray]]:
    base = resize_long_side(image, MAX_IMAGE_SIDE, only_shrink=True)
    candidates: list[tuple[str, np.ndarray]] = [("original", base)]

    long_side = max(base.shape[:2])
    if long_side < UPSCALE_SMALL_IMAGE_SIDE:
        candidates.append(("upscaled", resize_long_side(base, UPSCALE_SMALL_IMAGE_SIDE)))

    candidates.append(("enhanced", enhance_image(base)))

    if long_side < UPSCALE_SMALL_IMAGE_SIDE:
        candidates.append(("upscaled_enhanced", enhance_image(candidates[1][1])))

    return unique_images(candidates)


def create_representative_embedding(
    candidates: list[tuple[str, np.ndarray]],
) -> tuple[dict[str, Any], dict[str, str]]:
    errors: list[str] = []

    for backend in DETECTOR_BACKENDS:
        for variant_name, image in candidates:
            try:
                result = DeepFace.represent(
                    img_path=image,
                    model_name=MODEL_NAME,
                    detector_backend=backend,
                    enforce_detection=True,
                    align=True,
                    expand_percentage=EXPAND_PERCENTAGE,
                    max_faces=MAX_FACES,
                )
                best_face = choose_best_face(result, image.shape)
                if best_face is not None:
                    return best_face, {
                        "detector_backend": backend,
                        "image_variant": variant_name,
                    }
            except Exception as exception:
                errors.append(f"{backend}/{variant_name}: {type(exception).__name__}")
                logger.info("Face detection failed with %s/%s: %s", backend, variant_name, exception)

    haar_result = create_embedding_from_haar_face(candidates)
    if haar_result is not None:
        return haar_result

    if ALLOW_UNVERIFIED_FALLBACK:
        fallback_result = create_unverified_embedding(candidates[0][1])
        if fallback_result is not None:
            return fallback_result, {
                "detector_backend": "skip",
                "image_variant": "unverified_original",
            }

    logger.info("No face detected. Attempts: %s", "; ".join(errors))
    raise HTTPException(
        status_code=400,
        detail=(
            "Khong tim thay khuon mat ro trong anh. Hay upload anh co mat nhan vien "
            "ro hon, khong bi che, va co do sang tot."
        ),
    )


def choose_best_face(results: list[dict[str, Any]], image_shape: tuple[int, ...]) -> dict[str, Any] | None:
    if not results:
        return None

    image_h, image_w = image_shape[:2]

    def score(face: dict[str, Any]) -> float:
        area = face.get("facial_area") or {}
        face_w = max(float(area.get("w") or 0), 1.0)
        face_h = max(float(area.get("h") or 0), 1.0)
        confidence = face.get("face_confidence")
        if confidence is None:
            confidence = face.get("confidence", 1.0)
        confidence = max(float(confidence or 0.0), 0.05)
        return (face_w * face_h / max(float(image_w * image_h), 1.0)) * confidence

    return max(results, key=score)


def create_embedding_from_haar_face(
    candidates: list[tuple[str, np.ndarray]],
) -> tuple[dict[str, Any], dict[str, str]] | None:
    frontal = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_frontalface_default.xml")
    profile = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_profileface.xml")

    for variant_name, image in candidates:
        face_area = detect_haar_face(image, [frontal, profile])
        if face_area is None:
            continue

        cropped_face = crop_face(image, face_area, padding_ratio=0.45)
        result = create_unverified_embedding(cropped_face)
        if result is None:
            continue

        x, y, w, h = face_area
        result["facial_area"] = {"x": x, "y": y, "w": w, "h": h}
        result["face_confidence"] = result.get("face_confidence", 0.5)
        return result, {
            "detector_backend": "opencv_haar_crop",
            "image_variant": variant_name,
        }

    return None


def detect_haar_face(image: np.ndarray, classifiers: list[cv2.CascadeClassifier]) -> tuple[int, int, int, int] | None:
    gray = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
    gray = cv2.equalizeHist(gray)
    detections: list[tuple[int, int, int, int]] = []

    for classifier in classifiers:
        if classifier.empty():
            continue
        faces = classifier.detectMultiScale(
            gray,
            scaleFactor=1.05,
            minNeighbors=3,
            minSize=(MIN_HAAR_FACE_SIZE, MIN_HAAR_FACE_SIZE),
        )
        detections.extend(tuple(map(int, face)) for face in faces)

    if not detections:
        return None

    return max(detections, key=lambda face: face[2] * face[3])


def create_unverified_embedding(image: np.ndarray) -> dict[str, Any] | None:
    try:
        result = DeepFace.represent(
            img_path=image,
            model_name=MODEL_NAME,
            detector_backend="skip",
            enforce_detection=False,
            align=False,
        )
        return result[0] if result else None
    except Exception as exception:
        logger.info("Fallback embedding failed: %s", exception)
        return None


def crop_face(image: np.ndarray, face_area: tuple[int, int, int, int], padding_ratio: float) -> np.ndarray:
    x, y, w, h = face_area
    pad_x = int(w * padding_ratio)
    pad_y = int(h * padding_ratio)
    image_h, image_w = image.shape[:2]

    left = max(x - pad_x, 0)
    top = max(y - pad_y, 0)
    right = min(x + w + pad_x, image_w)
    bottom = min(y + h + pad_y, image_h)

    return image[top:bottom, left:right]


def resize_long_side(image: np.ndarray, target_side: int, only_shrink: bool = False) -> np.ndarray:
    height, width = image.shape[:2]
    long_side = max(height, width)

    if long_side == target_side or (only_shrink and long_side <= target_side):
        return image

    scale = target_side / float(long_side)
    interpolation = cv2.INTER_AREA if scale < 1 else cv2.INTER_CUBIC
    return cv2.resize(image, (int(width * scale), int(height * scale)), interpolation=interpolation)


def enhance_image(image: np.ndarray) -> np.ndarray:
    lab = cv2.cvtColor(image, cv2.COLOR_BGR2LAB)
    lightness, channel_a, channel_b = cv2.split(lab)
    clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
    enhanced_lightness = clahe.apply(lightness)
    enhanced = cv2.merge((enhanced_lightness, channel_a, channel_b))
    enhanced = cv2.cvtColor(enhanced, cv2.COLOR_LAB2BGR)

    blurred = cv2.GaussianBlur(enhanced, (0, 0), 1.0)
    return cv2.addWeighted(enhanced, 1.35, blurred, -0.35, 0)


def unique_images(candidates: list[tuple[str, np.ndarray]]) -> list[tuple[str, np.ndarray]]:
    unique: list[tuple[str, np.ndarray]] = []
    seen_shapes: set[tuple[str, tuple[int, ...]]] = set()

    for name, image in candidates:
        marker = (name, image.shape)
        if marker not in seen_shapes:
            unique.append((name, image))
            seen_shapes.add(marker)

    return unique
