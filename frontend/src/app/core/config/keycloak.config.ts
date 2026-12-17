import type { KeycloakConfig } from 'keycloak-js';

export const KEYCLOAK_CONFIG: KeycloakConfig = {
  url: 'http://localhost:8081',
  realm: 'team-task-manager',
  clientId: 'team-task-manager-frontend'
};