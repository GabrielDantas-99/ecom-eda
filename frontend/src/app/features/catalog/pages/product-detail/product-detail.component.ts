import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';

import { CardModule } from 'primeng/card';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { InputNumberModule } from 'primeng/inputnumber';
import { SkeletonModule } from 'primeng/skeleton';
import { MessageModule } from 'primeng/message';
import { DividerModule } from 'primeng/divider';
import { BreadcrumbModule } from 'primeng/breadcrumb';
import { MessageService } from 'primeng/api';
import { MenuItem } from 'primeng/api';

import { CatalogService } from '../../services/catalog.service';
import { Product } from '../../../../core/models';
import { addToCart } from '../../../checkout/store/cart.actions';
import { AppState } from '../../../../store/app.state';

@Component({
  selector: 'app-product-detail',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    CardModule,
    ButtonModule,
    TagModule,
    InputNumberModule,
    SkeletonModule,
    MessageModule,
    DividerModule,
    BreadcrumbModule
  ],
  templateUrl: './product-detail.component.html',
  styleUrl: './product-detail.component.scss'
})
export class ProductDetailComponent implements OnInit {

  product = signal<Product | null>(null);
  loading = signal(true);
  quantity = 1;
  breadcrumbs: MenuItem[] = [];
  home: MenuItem = { icon: 'pi pi-home', routerLink: '/catalog' };

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private catalogService: CatalogService,
    private store: Store<AppState>,
    private messageService: MessageService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id')!;
    this.catalogService.getProductById(id).subscribe({
      next: product => {
        this.product.set(product);
        this.loading.set(false);
        this.breadcrumbs = [
          { label: 'Catálogo', routerLink: '/catalog' },
          { label: product.categoryName },
          { label: product.name }
        ];
      },
      error: () => {
        this.loading.set(false);
        this.router.navigate(['/catalog']);
      }
    });
  }

  addToCart(): void {
    const product = this.product();
    if (!product) return;

    this.store.dispatch(addToCart({ product, quantity: this.quantity }));
    this.messageService.add({
      severity: 'success',
      summary: 'Adicionado!',
      detail: `${product.name} foi adicionado ao carrinho.`,
      life: 3000
    });
  }

  formatPrice(price: number): string {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(price);
  }
}
