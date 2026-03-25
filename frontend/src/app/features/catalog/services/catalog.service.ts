import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Product, Category, PageResponse } from '../../../core/models';

@Injectable({ providedIn: 'root' })
export class CatalogService {

  private readonly base = '/api/v1';

  constructor(private http: HttpClient) {}

  getProducts(params: {
    page?: number;
    size?: number;
    search?: string;
    categoryId?: string;
  } = {}): Observable<PageResponse<Product>> {
    let p = new HttpParams()
      .set('page', params.page ?? 0)
      .set('size', params.size ?? 12);

    if (params.search) p = p.set('search', params.search);
    if (params.categoryId) p = p.set('categoryId', params.categoryId);

    return this.http.get<PageResponse<Product>>(`${this.base}/products`, { params: p });
  }

  getProductById(id: string): Observable<Product> {
    return this.http.get<Product>(`${this.base}/products/${id}`);
  }

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.base}/categories`);
  }
}
