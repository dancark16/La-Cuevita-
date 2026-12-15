import { Component, ElementRef, Input, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StoreProductSummary } from '../../data/store.models';
import { ProductCardSkeletonComponent } from '../../shared/product-card-skeleton/product-card-skeleton.component';
import { ProductCardComponent } from '../../shared/product-card/product-card.component';

@Component({
  selector: 'app-featured-products',
  standalone: true,
  imports: [RouterLink, ProductCardComponent, ProductCardSkeletonComponent],
  templateUrl: './featured-products.component.html',
  styleUrl: './featured-products.component.scss',
})
export class FeaturedProductsComponent implements OnInit, OnDestroy {
  @Input({ required: true }) products!: StoreProductSummary[];
  @Input() loading = false;

  readonly skeletons = Array.from({ length: 4 });

  @ViewChild('track') private track?: ElementRef<HTMLElement>;
  private timer: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.startAutoplay();
  }

  ngOnDestroy(): void {
    this.stopAutoplay();
  }

  /** Mueve el carrusel una "página" (lo que se ve a la vez); al llegar al final vuelve al inicio. */
  move(direction: 1 | -1): void {
    const el = this.track?.nativeElement;
    if (!el) {
      return;
    }
    const atEnd = el.scrollLeft + el.clientWidth >= el.scrollWidth - 4;
    if (direction === 1 && atEnd) {
      el.scrollTo({ left: 0, behavior: 'smooth' });
    } else if (direction === -1 && el.scrollLeft <= 4) {
      el.scrollTo({ left: el.scrollWidth, behavior: 'smooth' });
    } else {
      el.scrollBy({ left: direction * el.clientWidth, behavior: 'smooth' });
    }
  }

  startAutoplay(): void {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      return;
    }
    this.stopAutoplay();
    this.timer = setInterval(() => {
      if (this.products?.length > 4 || window.innerWidth < 1024) {
        this.move(1);
      }
    }, 5000);
  }

  stopAutoplay(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }
}
