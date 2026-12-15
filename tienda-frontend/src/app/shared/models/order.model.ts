import { OrderStatus } from '../util/order-status';

export type DeliveryMethod = 'PICKUP' | 'SHIPPING';

export type IdentificationType = 'CEDULA' | 'RUC' | 'PASAPORTE';

export interface OrderItem {
  variantId: string;
  sku: string;
  productName: string;
  sizeLabel: string;
  colorName: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

export interface OrderAddress {
  line1: string;
  line2: string | null;
  city: string;
  province: string;
  reference: string | null;
}

export interface TrackingEvent {
  id: string;
  message: string;
  createdAt: string;
}

/** Seguimiento del envío: transportista, guía y novedades. */
export interface OrderTracking {
  carrierName: string | null;
  trackingNumber: string | null;
  trackingUrl: string | null;
  shippedAt: string;
  deliveredAt: string | null;
  events: TrackingEvent[];
}

export interface Order {
  id: string;
  orderNumber: number;
  status: OrderStatus;
  customerName: string;
  customerEmail: string;
  customerPhone: string | null;
  customerIdNumber: string;
  /** Vacío cuando la clienta retira en el local. */
  address: OrderAddress | null;
  items: OrderItem[];
  subtotal: number;
  discount: number;
  total: number;
  deliveryMethod: DeliveryMethod;
  shippingCost: number;
  paymentMethod: string | null;
  hasReceipt: boolean;
  receiptUploadedAt: string | null;
  adminNote: string | null;
  paidAt: string | null;
  shippedAt: string | null;
  createdAt: string;
  updatedAt: string;
  tracking: OrderTracking | null;
}

export interface CheckoutPayload {
  customerProfile: {
    idType: IdentificationType;
    idNumber: string;
    firstName: string | null;
    lastName: string | null;
    businessName: string | null;
    phone: string;
  };
  deliveryMethod: DeliveryMethod;
  address: {
    line1: string;
    line2: string | null;
    city: string;
    province: string;
    reference: string | null;
  } | null;
  items: { variantId: string; quantity: number }[];
}
