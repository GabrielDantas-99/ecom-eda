import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';

import { CardModule } from 'primeng/card';
import { ButtonModule } from 'primeng/button';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { SkeletonModule } from 'primeng/skeleton';
import { PaginatorModule, PaginatorState } from 'primeng/paginator';

import { ProfileService } from '../../services/profile.service';
import { Order, OrderStatus, PageResponse } from '../../../../core/models';

@Component({
  selector: 'app-order-history',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    CardModule,
    ButtonModule,
    TableModule,
    TagModule,
    SkeletonModule,
    PaginatorModule
  ],
  templateUrl: './order-history.component.html',
  styleUrl: './order-history.component.scss'
})
export class OrderHistoryComponent implements OnInit {

  orders = signal<Order[]>([]);
  loading = signal(true);
  totalRecords = signal(0);
  currentPage = 0;
  pageSize = 10;

  readonly statusLabel: Record<OrderStatus, string> = {
    PENDING: 'Pendente',
    STOCK_RESERVED: 'Estoque reservado',
    PAID: 'Pago',
    CANCELED: 'Cancelado'
  };

  readonly statusSeverity: Record<OrderStatus, string> = {
    PENDING: 'warn',
    STOCK_RESERVED: 'info',
    PAID: 'success',
    CANCELED: 'danger'
  };

  constructor(
    private profileService: ProfileService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.profileService.getMyOrders(this.currentPage, this.pageSize)
      .subscribe({
        next: (page: PageResponse<Order>) => {
          this.orders.set(page.content);
          this.totalRecords.set(page.totalElements);
          this.loading.set(false);
        },
        error: () => this.loading.set(false)
      });
  }

  onPageChange(event: PaginatorState): void {
    this.currentPage = event.page ?? 0;
    this.pageSize = event.rows ?? 10;
    this.load();
  }

  viewDetail(order: Order): void {
    this.router.navigate(['/profile/orders', order.id]);
  }

  /**
   * Helpers tipados para uso no template.
   * p-table fornece linhas como 'any', então o TypeScript
   * não consegue inferir OrderStatus automaticamente no template.
   * Métodos com tipagem explícita resolvem o problema.
   */
  getStatusLabel(status: OrderStatus): string {
    return this.statusLabel[status] ?? status;
  }

  getStatusSeverity(status: OrderStatus): string {
    return this.statusSeverity[status] ?? 'secondary';
  }

  asOrder(row: unknown): Order {
    return row as Order;
  }

  formatDate(date: string): string {
    return new Intl.DateTimeFormat('pt-BR', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    }).format(new Date(date));
  }

  formatPrice(price: number): string {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency', currency: 'BRL'
    }).format(price);
  }

  get skeletons(): number[] {
    return Array(5).fill(0);
  }
}
