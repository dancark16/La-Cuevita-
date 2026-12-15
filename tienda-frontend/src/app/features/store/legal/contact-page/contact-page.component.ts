import { Component, inject } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { LegalInfoService } from '../legal-info.service';

@Component({
  selector: 'app-contact-page',
  standalone: true,
  templateUrl: './contact-page.component.html',
  styleUrl: './contact-page.component.scss',
})
export class ContactPageComponent {
  readonly info = inject(LegalInfoService);
  /** Ubicación del local (La Cuevita, Machala). */
  readonly mapUrl: SafeResourceUrl = inject(DomSanitizer).bypassSecurityTrustResourceUrl(
    'https://maps.google.com/maps?q=-3.2570556,-79.9557306&z=17&output=embed',
  );
  readonly mapLink = 'https://maps.app.goo.gl/57d3mqziU7fgSEg36';
}
