FROM python:3.12-slim
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app app
COPY models.zip .
RUN python -m zipfile -e models.zip . \
    && rm models.zip \
    && test -s models/face_detection_yunet_2023mar.onnx \
    && test -s models/face_recognition_sface_2021dec.onnx
EXPOSE 8090
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8090"]
