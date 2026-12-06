jest.mock('../src/auth/jwks', () => ({
  getKeySet: () => jest.requireActual('./helpers/auth').testGetKey,
}));
