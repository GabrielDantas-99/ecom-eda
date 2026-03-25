import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged, switchMap } from 'rxjs/operators';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { CardModule } from 'primeng/card';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { SkeletonModule } from 'primeng/skeleton';
import { TagModule } from 'primeng/tag';
import { PaginatorModule, PaginatorState } from 'primeng/paginator';
import { IconFieldModule } from 'primeng/iconfield';
import { InputIconModule } from 'primeng/inputicon';
import { SelectModule } from 'primeng/select';

import { CatalogService } from '../../services/catalog.service';
import { Product, Category, PageResponse } from '../../../../core/models';
import { addToCart } from '../../../checkout/store/cart.actions';
import { AppState } from '../../../../store/app.state';

@Component({
  selector: 'app-product-list',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    CardModule,
    ButtonModule,
    InputTextModule,
    SkeletonModule,
    TagModule,
    PaginatorModule,
    IconFieldModule,
    InputIconModule,
    SelectModule
  ],
  templateUrl: './product-list.component.html',
  styleUrl: './product-list.component.scss'
})
export class ProductListComponent implements OnInit {

  products = signal<Product[]>([]);
  categories = signal<Category[]>([]);
  loading = signal(true);
  totalRecords = signal(0);

  searchTerm = '';
  selectedCategory: Category | null = null;
  currentPage = 0;
  pageSize = 12;

  private search$ = new Subject<string>();

  constructor(
    private catalogService: CatalogService,
    private store: Store<AppState>,
    private router: Router
  ) {
    this.search$.pipe(
      debounceTime(400),
      distinctUntilChanged(),
      switchMap(term => {
        this.loading.set(true);
        this.currentPage = 0;
        return this.catalogService.getProducts({
          page: 0,
          size: this.pageSize,
          search: term || undefined
        });
      }),
      takeUntilDestroyed()
    ).subscribe(r => this.handleResponse(r));
  }

  ngOnInit(): void {
    this.catalogService.getCategories().subscribe(cats => {
      this.categories.set(cats);
    });
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.catalogService.getProducts({
      page: this.currentPage,
      size: this.pageSize,
      search: this.searchTerm || undefined,
      categoryId: this.selectedCategory?.id
    }).subscribe(r => this.handleResponse(r));
  }

  private handleResponse(r: PageResponse<Product>): void {
    this.products.set(r.content);
    this.totalRecords.set(r.totalElements);
    this.loading.set(false);
  }

  onSearch(term: string): void {
    this.search$.next(term);
  }

  onCategoryChange(): void {
    this.currentPage = 0;
    this.load();
  }

  onPageChange(event: PaginatorState): void {
    this.currentPage = event.page ?? 0;
    this.pageSize = event.rows ?? 12;
    this.load();
  }

  addToCart(product: Product, event: Event): void {
    event.stopPropagation();
    this.store.dispatch(addToCart({ product, quantity: 1 }));
  }

  viewDetail(product: Product): void {
    this.router.navigate(['/catalog', product.id]);
  }

  formatPrice(price: number): string {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(price);
  }

  get skeletons(): number[] {
    return Array(this.pageSize).fill(0);
  }
}
