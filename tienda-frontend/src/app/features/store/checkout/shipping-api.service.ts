import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface ShippingQuote {
  cost: number;
  zoneCode: string;
  zoneName: string;
  billedKg: number;
}

@Injectable({ providedIn: 'root' })
export class ShippingApiService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/store/shipping`;

  quote(province: string, city: string, units: number): Observable<ShippingQuote> {
    const params = new HttpParams().set('province', province).set('city', city).set('units', units);
    return this.http.get<ShippingQuote>(`${this.url}/quote`, { params });
  }

  cities(province: string): Observable<string[]> {
    return this.http.get<string[]>(`${this.url}/cities`, { params: new HttpParams().set('province', province) });
  }
}
