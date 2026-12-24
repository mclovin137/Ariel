import { LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import pt from '@angular/common/locales/pt';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { Raiz } from './app/raiz';
import { rotas } from './app/rotas';

registerLocaleData(pt);
bootstrapApplication(Raiz, {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(rotas),
    { provide: LOCALE_ID, useValue: 'pt-BR' },
  ],
}).catch((erro) => console.error(erro));
