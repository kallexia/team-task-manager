import { HttpErrorResponse } from '@angular/common/http';

import {
  AuthenticationTokenError,
  getApiErrorMessage
} from './api-error-handler';

describe('API Error Handler', () => {

  const fallback = 'Operation failed.';

  it.each([
    [0, 'Unable to connect to the server. Please try again.'],
    [400, 'The submitted data is invalid. Please check your input.'],
    [401, 'Your session may have expired. Please sign in again.'],
    [403, 'You do not have permission to perform this action.'],
    [404, 'The requested resource was not found or is no longer accessible.'],
    [409, 'The request conflicts with the current task state. Please reopen the task and try again.'],
    [503, 'The service is temporarily unavailable. Please try again later.'],
    [500, fallback]
  ] as const)(
    'should handle HTTP status %i',
    (status, expectedMessage) => {

      const error = new HttpErrorResponse({ status });

      expect(getApiErrorMessage(error, fallback))
        .toBe(expectedMessage);

    }
  );

  it('should handle an invalid assignee response', () => {

    const error = new HttpErrorResponse({
      status: 400,
      error: {
        title: 'Invalid Assignee'
      }
    });

    expect(getApiErrorMessage(error, fallback))
      .toBe(
        'The selected user is no longer an eligible assignee. Please reload and try again.'
      );

  });

  it('should handle authentication token errors', () => {

    expect(
      getApiErrorMessage(
        new AuthenticationTokenError(),
        fallback
      )
    ).toBe(
      'Unable to authenticate. Please retry or sign in again.'
    );

  });

  it('should return the fallback for unknown errors', () => {

    expect(
      getApiErrorMessage(new Error('Unexpected error'), fallback)
    ).toBe(fallback);

  });

});