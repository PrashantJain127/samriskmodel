FROM python:3.12-slim

WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY data ./data
COPY src ./src
RUN python -m src.train

ENV RISK_SCORING_PORT=8765
EXPOSE 8765

CMD ["python", "-m", "src.api_server"]
