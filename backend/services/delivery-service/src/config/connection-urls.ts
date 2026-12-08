type Source = Record<string, string | undefined>;

function required(source: Source, name: string, urlName: string): string {
  const value = source[name];
  if (!value) {
    throw new Error(`${name} est obligatoire quand ${urlName} n'est pas fourni`);
  }
  return value;
}

function hostWithPort(host: string, defaultPort: string): string {
  return host.includes(':') ? host : `${host}:${defaultPort}`;
}

export function resolveDatabaseUrl(source: Source = process.env): string {
  if (source.DATABASE_URL) return source.DATABASE_URL;

  const user = encodeURIComponent(required(source, 'RDS_USER', 'DATABASE_URL'));
  const password = encodeURIComponent(required(source, 'RDS_PASSWORD', 'DATABASE_URL'));
  const host = hostWithPort(required(source, 'DB_HOST', 'DATABASE_URL'), source.DB_PORT ?? '5432');
  const name = source.DB_NAME ?? 'cooplogistics';
  const schema = source.DB_SCHEMA ?? 'delivery';
  const sslmode = source.DB_SSLMODE ?? 'require';

  return `postgresql://${user}:${password}@${host}/${name}?schema=${schema}&sslmode=${sslmode}`;
}

export function resolveRabbitmqUrl(source: Source = process.env): string {
  if (source.RABBITMQ_URL) return source.RABBITMQ_URL;

  const user = encodeURIComponent(required(source, 'RABBITMQ_USER', 'RABBITMQ_URL'));
  const password = encodeURIComponent(required(source, 'RABBITMQ_PASSWORD', 'RABBITMQ_URL'));
  const host = hostWithPort(
    required(source, 'RABBITMQ_HOST', 'RABBITMQ_URL'),
    source.RABBITMQ_PORT ?? '5671',
  );

  return `amqps://${user}:${password}@${host}`;
}
