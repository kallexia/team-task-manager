import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { catchError, from, switchMap, throwError } from 'rxjs';

import { AuthService } from '../auth/auth.service';
import { API_CONFIG } from '../config/api.config';
import {
  AuthenticationTokenError
} from '../errors/api-error-handler';

export const authInterceptor: HttpInterceptorFn = (req, next) => {

  const authService = inject(AuthService);

  const requestUrl = new URL(req.url, window.location.origin);
  const apiUrl = new URL(API_CONFIG.baseUrl);

  const isApiRequest =
    requestUrl.origin === apiUrl.origin &&
    (
      requestUrl.pathname === apiUrl.pathname ||
      requestUrl.pathname.startsWith(`${apiUrl.pathname}/`)
    );

  if (!isApiRequest) {
    return next(req);
  }

  return from(authService.getAccessToken()).pipe(

    catchError(() =>
    throwError(() => new AuthenticationTokenError())
    ),

    switchMap(token => {
      const authenticatedRequest = req.clone({
        setHeaders: {
          Authorization: `Bearer ${token}`
        }
      });

      return next(authenticatedRequest);
    })
  );
};