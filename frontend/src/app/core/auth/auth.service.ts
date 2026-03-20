import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

/**
 * Serviço de autenticação usando keycloak-js diretamente.
 *
 * Por que não usar keycloak-angular?
 * O keycloak-angular 19+ depreciou o KeycloakService baseado em classe
 * e está migrando para uma abordagem funcional ainda em transição.
 * Usar keycloak-js diretamente nos dá controle total e estabilidade.
 *
 * Signals: usamos signal() do Angular 19 para expor o estado de
 * autenticação de forma reativa sem precisar de BehaviorSubject.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {

  private keycloak: Keycloak;

  readonly isLoggedIn = signal(false);
  readonly userProfile = signal<{ name: string; email: string; initials: string } | null>(null);

  constructor() {
    this.keycloak = new Keycloak({
      url: environment.keycloak.url,
      realm: environment.keycloak.realm,
      clientId: environment.keycloak.clientId
    });
  }

  async init(): Promise<void> {
    const authenticated = await this.keycloak.init({
      onLoad: 'check-sso',
      checkLoginIframe: false,
      silentCheckSsoRedirectUri: window.location.origin + '/assets/silent-check-sso.html'
    });

    this.isLoggedIn.set(authenticated);

    if (authenticated) {
      await this.loadProfile();
    }
  }

  private async loadProfile(): Promise<void> {
    const profile = await this.keycloak.loadUserProfile();
    const name = `${profile.firstName ?? ''} ${profile.lastName ?? ''}`.trim();
    const initials = (profile.firstName?.charAt(0) ?? 'U').toUpperCase();
    this.userProfile.set({ name, email: profile.email ?? '', initials });
  }

  async getToken(): Promise<string> {
    await this.keycloak.updateToken(30);
    return this.keycloak.token ?? '';
  }

  login(): Promise<void> {
    return this.keycloak.login({ redirectUri: window.location.href });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin });
  }

  hasRole(role: string): boolean {
    return this.keycloak.hasRealmRole(role);
  }
}
