# Face Recognition Service

Service FastAPI nay nhan anh khuon mat va tra ve embedding cho Spring Boot luu vao SQL Server.

## Cai dat

```bash
cd face-service
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
```

## Chay service

```bash
uvicorn face_service:app --host 0.0.0.0 --port 8000
```

## Test truc tiep

```bash
curl -X POST "http://localhost:8000/faces/embedding" -F "file=@face.jpg"
```
