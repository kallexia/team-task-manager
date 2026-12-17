import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';

import { KEYCLOAK_CONFIG } from '../config/keycloak.config';

@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private readonly keycloak = new Keycloak(KEYCLOAK_CONFIG);

  async initialize(): Promise<void> {
    await this.keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false
    });
  }

  isAuthenticated(): boolean {
    return this.keycloak.authenticated === true;
  }

  async login(): Promise<void> {
    await this.keycloak.login({
      redirectUri: `${window.location.origin}/tasks`
    });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({
      redirectUri: window.location.origin
    });
  }

  hasRole(role: string): boolean {
    return this.keycloak.hasRealmRole(role);
  }

  isAssigner(): boolean {
    return this.hasRole('assigner');
  }

  isAssignee(): boolean {
    return this.hasRole('assignee');
  }

  getDisplayName(): string {
    return this.keycloak.tokenParsed?.['name']
      || this.keycloak.tokenParsed?.['preferred_username']
      || '';
  }

  async getAccessToken(): Promise<string> {
    if (!this.isAuthenticated()) {
      throw new Error('User is not authenticated.');
    }

    await this.keycloak.updateToken(30);

    const token = this.keycloak.token;

    if (!token) {
      throw new Error('Access token is unavailable.');
    }

    return token;
  }
}