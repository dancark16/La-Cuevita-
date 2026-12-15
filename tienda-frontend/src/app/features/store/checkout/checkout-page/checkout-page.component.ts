import { SelectComponent, SelectOption } from '../../../../shared/components/select/select.component';
import { HttpErrorResponse } from '@angular/common/http';
import { CurrencyPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, debounceTime, of, switchMap } from 'rxjs';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { Router, RouterLink } from '@angular/router';
import { StoreSettingsService } from '../../../../core/settings/store-settings.service';
import { CartService } from '../../cart/cart.service';
import { OrderApiService } from '../../orders/order-api.service';
import { ShippingApiService, ShippingQuote } from '../shipping-api.service';
import { CheckoutPayload, DeliveryMethod, IdentificationType } from '../../../../shared/models/order.model';

const PROVINCES = [
  'Azuay', 'Bolívar', 'Cañar', 'Carchi', 'Chimborazo', 'Cotopaxi', 'El Oro', 'Esmeraldas',
  'Galápagos', 'Guayas', 'Imbabura', 'Loja', 'Los Ríos', 'Manabí', 'Morona Santiago', 'Napo',
  'Orellana', 'Pastaza', 'Pichincha', 'Santa Elena', 'Santo Domingo de los Tsáchilas',
  'Sucumbíos', 'Tungurahua', 'Zamora Chinchipe',
];

@Component({
  selector: 'app-checkout-page',
  standalone: true,
  imports: [SelectComponent, ReactiveFormsModule, RouterLink, CurrencyPipe],
  templateUrl: './checkout-page.component.html',
  styleUrl: './checkout-page.component.scss',
})
export class CheckoutPageComponent {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly orders = inject(OrderApiService);
  private readonly shippingApi = inject(ShippingApiService);
  readonly cart = inject(CartService);

  readonly provinces = PROVINCES;
  readonly provinceOptions: SelectOption[] = PROVINCES.map((province) => ({ value: province, label: province }));
  readonly idTypeOptions: SelectOption[] = [
    { value: 'CEDULA', label: 'Cédula' },
    { value: 'RUC', label: 'RUC' },
    { value: 'PASAPORTE', label: 'Pasaporte' },
  ];
  private readonly settings = inject(StoreSettingsService).settings;
  readonly bankNames = computed(() => this.settings().bankNames);
  readonly payphoneEnabled = computed(() => this.settings().payphoneEnabled);
  /** Ubicación del local (La Cuevita, Machala) para el mapa del retiro. */
  readonly mapUrl: SafeResourceUrl = inject(DomSanitizer).bypassSecurityTrustResourceUrl(
    'https://maps.google.com/maps?q=-3.2570556,-79.9557306&z=17&output=embed',
  );
  readonly mapLink = 'https://maps.app.goo.gl/57d3mqziU7fgSEg36';
  readonly headOfficeAddress = computed(() => this.settings().headOfficeAddress);
  readonly delivery = signal<DeliveryMethod>('SHIPPING');
  readonly quote = signal<ShippingQuote | null>(null);
  readonly quoting = signal(false);
  readonly cities = signal<string[]>([]);
  /** Envío que se suma al total: cero si retira en el local o si aún no eligió ciudad. */
  readonly shippingCost = computed(() => (this.delivery() === 'SHIPPING' ? (this.quote()?.cost ?? 0) : 0));
  readonly total = computed(() => this.cart.subtotal() + this.shippingCost());
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    idType: ['CEDULA' as IdentificationType, Validators.required],
    idNumber: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(20)]],
    firstName: ['', Validators.required],
    lastName: [''],
    phone: ['', [Validators.required, Validators.pattern(/^[+\d][\d\s-]{7,16}$/)]],
    line1: ['', Validators.required],
    city: ['', Validators.required],
    province: ['', Validators.required],
    reference: [''],
    accept: [false, Validators.requiredTrue],
  });

  constructor() {
    // Al cambiar provincia o ciudad se vuelve a calcular el envío
    const province$ = this.form.controls.province.valueChanges;
    province$.pipe(takeUntilDestroyed(inject(DestroyRef))).subscribe((province) => {
      this.cities.set([]);
      if (province) {
        this.shippingApi.cities(province).pipe(catchError(() => of([] as string[]))).subscribe((list) => this.cities.set(list));
      }
    });
    this.form.valueChanges
      .pipe(
        debounceTime(300),
        switchMap((value) => {
          const province = value.province ?? '';
          if (this.delivery() !== 'SHIPPING' || !province) {
            this.quote.set(null);
            return of(null);
          }
          const units = this.cart.lines().reduce((sum, line) => sum + line.quantity, 0);
          this.quoting.set(true);
          return this.shippingApi.quote(province, value.city ?? '', units).pipe(catchError(() => of(null)));
        }),
        takeUntilDestroyed(inject(DestroyRef)),
      )
      .subscribe((quote) => {
        this.quoting.set(false);
        this.quote.set(quote);
      });
  }

  setDelivery(method: DeliveryMethod): void {
    this.delivery.set(method);
    const pickup = method === 'PICKUP';
    for (const name of ['line1', 'city', 'province'] as const) {
      const control = this.form.controls[name];
      if (pickup) {
        control.clearValidators();
      } else {
        control.setValidators(Validators.required);
      }
      control.updateValueAndValidity({ emitEvent: false });
    }
    // Vuelve a calcular con los datos que ya hay escritos
    this.form.updateValueAndValidity();
  }

  invalid(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.touched && control.invalid;
  }

  submit(): void {
    if (this.cart.lines().length === 0) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const value = this.form.getRawValue();
    const isCompany = value.idType === 'RUC';
    const payload: CheckoutPayload = {
      customerProfile: {
        idType: value.idType,
        idNumber: value.idNumber.trim(),
        firstName: isCompany ? null : value.firstName.trim(),
        lastName: isCompany ? null : value.lastName.trim() || null,
        businessName: isCompany ? value.firstName.trim() : null,
        phone: value.phone.trim(),
      },
      deliveryMethod: this.delivery(),
      address:
        this.delivery() === 'PICKUP'
          ? null
          : {
              line1: value.line1.trim(),
              line2: null,
              city: value.city.trim(),
              province: value.province,
              reference: value.reference.trim() || null,
            },
      items: this.cart.lines().map((line) => ({ variantId: line.variantId, quantity: line.quantity })),
    };

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.orders.checkout(payload).subscribe({
      next: (order) => {
        this.cart.clear();
        this.router.navigate(['/pedido', order.id]);
      },
      error: (error: HttpErrorResponse) => {
        this.submitting.set(false);
        this.errorMessage.set(this.messageFor(error));
      },
    });
  }

  private messageFor(error: HttpErrorResponse): string {
    const message = (error.error as { message?: string } | null)?.message;
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor.';
    }
    if (error.status === 409 || error.status === 400) {
      return message ?? 'Revisa los datos e intenta de nuevo.';
    }
    return 'No pudimos crear tu pedido. Intenta de nuevo.';
  }
}
