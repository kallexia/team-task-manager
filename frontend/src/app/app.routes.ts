import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'tasks',
    pathMatch: 'full'
  },
  {
    path: 'tasks',
    loadComponent: () =>
      import('./features/tasks/pages/task-list/task-list')
        .then(m => m.TaskList)
  },
  {
    path: '**',
    redirectTo: 'tasks'
  }
];