import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { MessageService } from 'primeng/api';
import { catchError, throwError } from 'rxjs';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const messageService = inject(MessageService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      let detail = 'Ocorreu um erro inesperado.';

      if (error.error?.detail) detail = error.error.detail;
      else if (error.status === 401) detail = 'Sessão expirada. Faça login novamente.';
      else if (error.status === 403) detail = 'Você não tem permissão para esta ação.';
      else if (error.status === 404) detail = 'Recurso não encontrado.';
      else if (error.status === 500) detail = 'Erro interno do servidor.';

      messageService.add({ severity: 'error', summary: 'Erro', detail, life: 5000 });

      return throwError(() => error);
    })
  );
};
