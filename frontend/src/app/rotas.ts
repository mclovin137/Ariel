import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { Sessao } from './sessao';

const autenticado: CanActivateFn = async () => {
  const roteador = inject(Router);
  return (await inject(Sessao).carregar()) ? true : roteador.parseUrl('/entrar');
};

const operador: CanActivateFn = async () => {
  const roteador = inject(Router);
  const usuario = await inject(Sessao).carregar();
  return usuario?.papel === 'OPERADOR' ? true : roteador.parseUrl('/');
};

export const rotas: Routes = [
  { path: 'entrar', title: 'Entrar · Ariel', loadComponent: () => import('./paginas/entrar') },
  {
    path: '',
    canActivate: [autenticado],
    children: [
      { path: '', pathMatch: 'full', title: 'Cotar · Ariel', loadComponent: () => import('./paginas/cotar') },
      { path: 'embarques', title: 'Embarques · Ariel', loadComponent: () => import('./paginas/embarques') },
      { path: 'embarques/:id', title: 'Embarque · Ariel', loadComponent: () => import('./paginas/embarque') },
      { path: 'rotas', title: 'Rotas · Ariel', loadComponent: () => import('./paginas/rotas') },
      { path: 'avisos', title: 'Avisos · Ariel', loadComponent: () => import('./paginas/avisos') },
      { path: 'tabelas', canActivate: [operador], title: 'Tabelas · Ariel', loadComponent: () => import('./paginas/tabelas') },
    ],
  },
  { path: '**', redirectTo: '' },
];
