import { resolveDatabaseUrl, resolveRabbitmqUrl } from '../../src/config/connection-urls';

describe('resolveDatabaseUrl', () => {
  it('utilise DATABASE_URL tel quel quand il est fourni (local, docker-compose)', () => {
    expect(resolveDatabaseUrl({ DATABASE_URL: 'postgresql://a:b@h:5433/db' })).toBe(
      'postgresql://a:b@h:5433/db',
    );
  });

  it('construit l’URL AWS et encode les caractères spéciaux du mot de passe', () => {
    const url = resolveDatabaseUrl({
      DB_HOST: 'rds.eu-west-3.amazonaws.com:5432',
      RDS_USER: 'cooplogistics_admin',
      RDS_PASSWORD: 'p@ss:w/rd#?',
    });

    expect(url).toBe(
      'postgresql://cooplogistics_admin:p%40ss%3Aw%2Frd%23%3F@rds.eu-west-3.amazonaws.com:5432/cooplogistics?schema=delivery&sslmode=require',
    );
    expect(new URL(url).password).toBe('p%40ss%3Aw%2Frd%23%3F');
  });

  it('ajoute le port par défaut si l’hôte n’en a pas', () => {
    expect(resolveDatabaseUrl({ DB_HOST: 'db', RDS_USER: 'u', RDS_PASSWORD: 'p' })).toContain(
      '@db:5432/',
    );
  });

  it('signale la variable manquante', () => {
    expect(() => resolveDatabaseUrl({ RDS_USER: 'u', RDS_PASSWORD: 'p' })).toThrow(
      'DB_HOST est obligatoire',
    );
  });
});

describe('resolveRabbitmqUrl', () => {
  it('utilise RABBITMQ_URL tel quel quand il est fourni', () => {
    expect(resolveRabbitmqUrl({ RABBITMQ_URL: 'amqp://coop:x@rabbitmq:5672' })).toBe(
      'amqp://coop:x@rabbitmq:5672',
    );
  });

  it('construit une URL AMQPS (TLS, port 5671) pour Amazon MQ', () => {
    expect(
      resolveRabbitmqUrl({
        RABBITMQ_HOST: 'b-123.mq.eu-west-3.amazonaws.com',
        RABBITMQ_USER: 'cooplogistics_mq',
        RABBITMQ_PASSWORD: 'secret',
      }),
    ).toBe('amqps://cooplogistics_mq:secret@b-123.mq.eu-west-3.amazonaws.com:5671');
  });
});
