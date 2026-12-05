process.env.DATABASE_URL ??= 'postgresql://test:test@localhost:5433/test?schema=delivery';
process.env.RABBITMQ_URL ??= 'amqp://test:test@localhost:5672';
process.env.S3_ACCESS_KEY ??= 'test';
process.env.S3_SECRET_KEY ??= 'test';
