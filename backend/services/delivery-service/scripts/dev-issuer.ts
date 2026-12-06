import { createServer } from 'node:http';
import { exportJWK, generateKeyPair, SignJWT } from 'jose';

const PORT = 8181;
const ISSUER = `http://localhost:${PORT}/realms/dev`;
const AUDIENCE = 'order-coop-api';
const KEY_ID = `dev-${Date.now()}`;

const UTILISATEURS = [
  { variable: 'chauffeur', sub: 'chauffeur-1', roles: ['CHAUFFEUR'] },
  { variable: 'membre', sub: 'membre-1', roles: ['MEMBRE_COOP'] },
  { variable: 'admin', sub: 'admin-1', roles: ['PLATEFORME_ADMIN'] },
];

async function main(): Promise<void> {
  const { publicKey, privateKey } = await generateKeyPair('RS256');
  const jwk = { ...(await exportJWK(publicKey)), kid: KEY_ID, alg: 'RS256', use: 'sig' };

  createServer((req, res) => {
    if (req.url === '/realms/dev/protocol/openid-connect/certs') {
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ keys: [jwk] }));
      return;
    }
    res.writeHead(404).end();
  }).listen(PORT, () => {
    console.log(`Émetteur de développement : ${ISSUER}`);
    console.log('Clés publiques (JWKS) servies sur /realms/dev/protocol/openid-connect/certs\n');
  });

  console.log('Collez ces lignes dans un autre terminal PowerShell :\n');
  for (const utilisateur of UTILISATEURS) {
    const token = await new SignJWT({ realm_access: { roles: utilisateur.roles } })
      .setProtectedHeader({ alg: 'RS256', kid: KEY_ID })
      .setSubject(utilisateur.sub)
      .setIssuer(ISSUER)
      .setAudience(AUDIENCE)
      .setIssuedAt()
      .setExpirationTime('8h')
      .sign(privateKey);

    console.log(`$${utilisateur.variable} = '${token}'`);
  }
  console.log('\n(Les jetons ne sont valides que tant que ce script tourne.)');
}

void main();
