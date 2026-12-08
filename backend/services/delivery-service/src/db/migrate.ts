import { execFileSync } from 'node:child_process';
import { resolveDatabaseUrl } from '../config/connection-urls';

// Applique les migrations Prisma. Utilisé par l'image Docker "migrate" :
// en local DATABASE_URL suffit, sur AWS l'URL est construite à partir de
// DB_HOST + RDS_USER/RDS_PASSWORD (mot de passe encodé).
const prismaCli = require.resolve('prisma/build/index.js');

execFileSync(process.execPath, [prismaCli, 'migrate', 'deploy'], {
  stdio: 'inherit',
  env: { ...process.env, DATABASE_URL: resolveDatabaseUrl() },
});
