import { HttpErrorResponse } from '@angular/common/http';

export class AuthenticationTokenError extends Error {

  constructor() {
    super('Authentication token is unavailable.');
    this.name = 'AuthenticationTokenError';
  }

}

export function getApiErrorMessage(
  error: unknown,
  fallbackMessage: string
): string {

  if (error instanceof AuthenticationTokenError) {
    return 'Unable to authenticate. Please retry or sign in again.';
  }

  if (!(error instanceof HttpErrorResponse)) {
    return fallbackMessage;
  }

  switch (error.status) {

    case 0:
      return 'Unable to connect to the server. Please try again.';

    case 400:

      if (error.error?.title === 'Invalid Assignee') {
        return 'The selected user is no longer an eligible assignee. Please reload and try again.';
      }

      return 'The submitted data is invalid. Please check your input.';

    case 401:
      return 'Your session may have expired. Please sign in again.';

    case 403:
      return 'You do not have permission to perform this action.';

    case 404:
      return 'The requested resource was not found or is no longer accessible.';

    case 409:
      return 'The request conflicts with the current task state. Please reopen the task and try again.';

    case 503:
      return 'The service is temporarily unavailable. Please try again later.';

    default:
      return fallbackMessage;

  }

}