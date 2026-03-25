import { Component, OnInit, OnDestroy, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';

import { CardModule } from 'primeng/card';
import { ButtonModule } from 'primeng/button';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { TagModule } from 'primeng/tag';
import { TimelineModule } from 'primeng/timeline';
import { DividerModule } from 'primeng/divider';

import { OrderService } from '../../services/order.service';
import { Order, OrderStatus } from '../../../../core/models';

interface TimelineEvent {
  status: string;
  label: string;
  icon: string;
  color: string;
  date?: string;
}

@Component({
  selector: 'app-order-confirm',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    CardModule,
    ButtonModule,
    ProgressSpinnerModule,
    TagModule,
    TimelineModule,
    DividerModule
  ],
  templateUrl: './order-confirm.component.html',
  styleUrl: './order-confirm.component.scss'
})
export class OrderConfirmComponent implements OnInit, OnDestroy {

  order = signal<Order | null>(null);
  polling = signal(true);
  private sub?: Subscription;

  readonly statusLabels: Record<OrderStatus, string> = {
    PENDING: 'Aguardando processamento',
    STOCK_RESERVED: 'Estoque reservado',
    PAID: 'Pagamento confirmado',
    CANCELED: 'Pedido cancelado'
  };

  readonly statusSeverity: Record<OrderStatus, string> = {
    PENDING: 'warn',
    STOCK_RESERVED: 'info',
    PAID: 'success',
    CANCELED: 'danger'
  };

  constructor(
    private route: ActivatedRoute,
    private orderService: OrderService
  ) {}

  ngOnInit(): void {
    const orderId = this.route.snapshot.paramMap.get('orderId')!;

    /**
     * pollOrderStatus emite a cada 3s enquanto o pedido estiver
     * em PENDING ou STOCK_RESERVED. Completa automaticamente
     * ao atingir PAID ou CANCELED.
     */
    this.sub = this.orderService.pollOrderStatus(orderId).subscribe({
      next: order => {
        this.order.set(order);
        if (order.status === 'PAID' || order.status === 'CANCELED') {
          this.polling.set(false);
        }
      },
      error: () => this.polling.set(false)
    });
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }

  get timelineEvents(): TimelineEvent[] {
    const current = this.order()?.status;
    const statuses: OrderStatus[] = ['PENDING', 'STOCK_RESERVED', 'PAID'];

    return statuses.map(status => ({
      status,
      label: this.statusLabels[status],
      icon: this.getIcon(status),
      color: this.getColor(status, current)
    }));
  }

  private getIcon(status: OrderStatus): string {
    const icons: Record<OrderStatus, string> = {
      PENDING: 'pi pi-clock',
      STOCK_RESERVED: 'pi pi-box',
      PAID: 'pi pi-check-circle',
      CANCELED: 'pi pi-times-circle'
    };
    return icons[status];
  }

  private getColor(status: OrderStatus, current?: OrderStatus): string {
    const order = ['PENDING', 'STOCK_RESERVED', 'PAID'];
    const currentIdx = order.indexOf(current ?? 'PENDING');
    const statusIdx = order.indexOf(status);

    if (current === 'CANCELED') return statusIdx === 0 ? '#ef4444' : '#94a3b8';
    return statusIdx <= currentIdx ? '#22c55e' : '#94a3b8';
  }

  formatPrice(price: number): string {
    return new Intl.NumberFormat('pt-BR', {
      style: 'currency',
      currency: 'BRL'
    }).format(price);
  }
}
