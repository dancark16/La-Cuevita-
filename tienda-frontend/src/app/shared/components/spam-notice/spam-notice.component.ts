import { Component } from '@angular/core';

/**
 * Aviso destacado para cada momento en que la tienda envía un correo: mientras la cuenta de envío
 * sea nueva, muchos caen en spam. El texto propio de cada pantalla va dentro de la etiqueta.
 */
@Component({
  selector: 'app-spam-notice',
  standalone: true,
  template: `
    <span class="material-icons icon" aria-hidden="true">report</span>
    <div>
      <strong class="title">¡Revisa tu carpeta de SPAM!</strong>
      <p class="text"><ng-content /> Si lo encuentras ahí, márcalo como «No es spam».</p>
    </div>
  `,
  styles: `
    :host {
      display: flex;
      align-items: flex-start;
      gap: 0.75rem;
      padding: 0.875rem 1rem;
      border: 2px solid #f0a500;
      border-radius: 0.75rem;
      background: #fff7e0;
      color: #5c3d00;
      text-align: left;
    }

    .icon {
      flex: none;
      font-size: 1.75rem;
      color: #d97706;
    }

    .title {
      display: block;
      font-size: 1rem;
      font-weight: 800;
    }

    .text {
      margin-top: 0.125rem;
      font-size: 0.875rem;
      line-height: 1.45;
    }
  `,
})
export class SpamNoticeComponent {}
