import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface ShippingZone {
  code: string;
  name: string;
  basePrice: number;
  extraKgPrice: number;
  cities: number;
}

@Injectable({ providedIn: 'root' })
export class ShippingZonesService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/admin/shipping/zones`;

  list(): Observable<ShippingZone[]> {
    return this.http.get<ShippingZone[]>(this.url);
  }

  update(code: string, basePrice: number, extraKgPrice: number): Observable<ShippingZone> {
    return this.http.put<ShippingZone>(`${this.url}/${code}`, { basePrice, extraKgPrice });
  }
}
