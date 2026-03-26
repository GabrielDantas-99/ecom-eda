import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';

import { CardModule } from 'primeng/card';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { TimelineModule } from 'primeng/timeline';
import { DividerModule } from 'primeng/divider';
import { SkeletonModule } from 'primeng/skeleton';
import { TableModule } from 'primeng/table';

import { ProfileService } from '../../services/profile.service';
import { Order, OrderStatus, OrderStatusHistory } from '../../../../core/models';

interface TimelineEvent {
  label: string;
  icon: string;
  color: string;
  date: string;
}

@Component({
  selector: 'app-order-detail',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    CardModule,
    ButtonModule,
    TagModule,
    TimelineModule,
    DividerModule,
    SkeletonModule,
    TableModule
  ],
  templateUrl: './order-detail.component.html',
  styleUrl: './order-detail.component.scss'
})
export class OrderDetailComponent implements OnInit {

  order = signal<Order | null>(null);
  history = signal<OrderStatusHistory[]>([]);
  loading = signal(true);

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

  readonly statusIcon: Record<OrderStatus, string> = {
    PENDING: 'pi pi-clock',
    STOCK_RESERVED: 'pi pi-box',
    PAID: 'pi pi-check-circle',
    CANCELED: 'pi pi-times-circle'
  };

  constructor(
    private route: ActivatedRoute,
    private profileService: ProfileService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id')!;

    /**
     * forkJoin: executa as duas requisições em paralelo
     * e emite quando ambas completam.
     * Mais eficiente que encadear sequencialmente.
     */
    forkJoin({
      order: this.profileService.getOrderById(id),
      history: this.profileService.getOrderHistory(id)
    }).subscribe({
      next: ({ order, history }) => {
        this.order.set(order);
        this.history.set(history);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  get timelineEvents(): TimelineEvent[] {
    return this.history().map(h => ({
      label: this.statusLabel[h.toStatus] ?? h.toStatus,
      icon: this.statusIcon[h.toStatus] ?? 'pi pi-circle',
      color: this.getColor(h.toStatus),
      date: this.formatDate(h.occurredAt)
    }));
  }

  private getColor(status: OrderStatus): string {
    const colors: Record<OrderStatus, string> = {
      PENDING: '#f59e0b',
      STOCK_RESERVED: '#3b82f6',
      PAID: '#22c55e',
      CANCELED: '#ef4444'
    };
    return colors[status] ?? '#94a3b8';
  }

  formatDate(date: string): string {
    return new Intl.DateTimeFormat('pt-BR', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit', second: '2-digit'
    }).format(new Date(date));
  }

  formatPrice(price: number): string {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency', currency: 'BRL'
    }).format(price);
  }
}
