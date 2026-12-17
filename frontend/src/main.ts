import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

bootstrapApplication(App, appConfig)
  .catch(() => {

    console.error('Application initialization failed.');

    const root = document.querySelector('app-root')
      ?? document.body;

    const container = document.createElement('main');
    container.setAttribute('role', 'alert');

    const heading = document.createElement('h1');
    heading.textContent = 'Unable to start the application';

    const message = document.createElement('p');
    message.textContent =
      'Please check your connection and try again.';

    const retryButton = document.createElement('button');
    retryButton.type = 'button';
    retryButton.textContent = 'Retry';

    retryButton.addEventListener('click', () => {
      window.location.reload();
    });

    container.append(heading, message, retryButton);

    root.replaceChildren(container);

  });