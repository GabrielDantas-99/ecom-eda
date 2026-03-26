import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Order, OrderStatusHistory, PageResponse } from '../../../core/models';

@Injectable({ providedIn: 'root' })
export class ProfileService {

  private readonly base = '/api/v1/orders';

  constructor(private http: HttpClient) {}

  /**
   * Em dev usamos X-Customer-Id como stub.
   * Em prod o JWT no header Authorization identifica o usuário.
   */
  private devHeaders(): HttpHeaders {
    return new HttpHeaders({
      'X-Customer-Id': '00000000-0000-0000-0000-000000000001'
    });
  }

  getMyOrders(page = 0, size = 10): Observable<PageResponse<Order>> {
    return this.http.get<PageResponse<Order>>(
      `${this.base}?page=${page}&size=${size}`,
      { headers: this.devHeaders() }
    );
  }

  getOrderById(id: string): Observable<Order> {
    return this.http.get<Order>(`${this.base}/${id}`, {
      headers: this.devHeaders()
    });
  }

  getOrderHistory(id: string): Observable<OrderStatusHistory[]> {
    return this.http.get<OrderStatusHistory[]>(
      `${this.base}/${id}/history`,
      { headers: this.devHeaders() }
    );
  }
}
