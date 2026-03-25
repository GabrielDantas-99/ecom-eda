import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class AuthService {

  private keycloak: Keycloak;

  readonly isLoggedIn = signal(false);
  readonly userProfile = signal<{
    name: string;
    email: string;
    initials: string;
  } | null>(null);

  constructor() {
    this.keycloak = new Keycloak({
      url: environment.keycloak.url,
      realm: environment.keycloak.realm,
      clientId: environment.keycloak.clientId
    });
  }

  async init(): Promise<void> {
    try {
      /**
       * Não usamos onLoad: 'check-sso' pois causa tentativa de
       * carregamento de iframe cross-origin bloqueada pelo Chrome.
       *
       * Com onLoad não definido, o Keycloak inicializa sem tentar
       * fazer login automático. O usuário faz login explicitamente
       * ao clicar em "Entrar" ou ao acessar uma rota protegida.
       *
       * O token é verificado se já existir na sessão via
       * responseMode: 'fragment' que o Keycloak deixa na URL.
       */
      const authenticated = await this.keycloak.init({
        checkLoginIframe: false,
        pkceMethod: 'S256'
      });

      this.isLoggedIn.set(authenticated);

      if (authenticated) {
        await this.loadProfile();
      }
    } catch (error) {
      console.warn('Keycloak unavailable, continuing without auth.');
      this.isLoggedIn.set(false);
    }
  }

  private async loadProfile(): Promise<void> {
    try {
      const profile = await this.keycloak.loadUserProfile();
      const name = `${profile.firstName ?? ''} ${profile.lastName ?? ''}`.trim();
      const initials = (profile.firstName?.charAt(0) ?? 'U').toUpperCase();
      this.userProfile.set({ name, email: profile.email ?? '', initials });
    } catch {
      // ignora
    }
  }

  async getToken(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
      return this.keycloak.token ?? '';
    } catch {
      return '';
    }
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
