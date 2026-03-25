import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, timer } from 'rxjs';
import { switchMap, takeWhile } from 'rxjs/operators';
import {
  Order,
  OrderStatusHistory,
  CreateOrderRequest,
  PageResponse
} from '../../../core/models';
import { AuthService } from '../../../core/auth/auth.service';

@Injectable({ providedIn: 'root' })
export class OrderService {

  private readonly base = '/api/v1/orders';

  constructor(
    private http: HttpClient,
    private auth: AuthService
  ) {}

  /**
   * Em dev, o Order Service usa X-Customer-Id como stub de autenticação.
   * Em prod, o JWT no Authorization header é validado pelo Spring Security
   * e o customerId é extraído do token.
   */
  private devHeaders(): HttpHeaders {
    const profile = this.auth.userProfile();
    if (profile) return new HttpHeaders();
    // Stub para desenvolvimento sem login
    return new HttpHeaders({
      'X-Customer-Id': '00000000-0000-0000-0000-000000000001'
    });
  }

  createOrder(request: CreateOrderRequest): Observable<Order> {
    return this.http.post<Order>(this.base, request, {
      headers: this.devHeaders()
    });
  }

  getOrderById(id: string): Observable<Order> {
    return this.http.get<Order>(`${this.base}/${id}`, {
      headers: this.devHeaders()
    });
  }

  getMyOrders(page = 0, size = 10): Observable<PageResponse<Order>> {
    return this.http.get<PageResponse<Order>>(
      `${this.base}?page=${page}&size=${size}`,
      { headers: this.devHeaders() }
    );
  }

  getOrderHistory(id: string): Observable<OrderStatusHistory[]> {
    return this.http.get<OrderStatusHistory[]>(
      `${this.base}/${id}/history`,
      { headers: this.devHeaders() }
    );
  }

  pollOrderStatus(orderId: string): Observable<Order> {
    return timer(0, 3000).pipe(
      switchMap(() => this.getOrderById(orderId)),
      takeWhile(
        order => order.status === 'PENDING' || order.status === 'STOCK_RESERVED',
        true
      )
    );
  }
}
