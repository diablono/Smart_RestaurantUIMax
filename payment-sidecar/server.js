import express from 'express';
import crypto from 'node:crypto';

const app = express();
app.use(express.json({ limit: '1mb' }));

const port = Number(process.env.PORT || 3001);
const merchantId = process.env.SEPAY_MERCHANT_ID || '';
const secretKey = process.env.SEPAY_SECRET_KEY || '';
const javaWebhookUrl = process.env.JAVA_WEBHOOK_URL || 'http://localhost:9999/Smart-Restaurant/api/payments/sepay/webhook';
const javaWebhookSecret = process.env.SEPAY_WEBHOOK_SHARED_SECRET || '';

const SEPAY_CHECKOUT_URL = 'https://sandbox.sepay.vn/payment/checkout';

app.get('/health', (_req, res) => {
  res.json({ success: true, service: 'sepay-sidecar', env: 'sandbox' });
});

app.post('/api/sepay/checkout-session', (req, res) => {
  try {
    if (!merchantId || !secretKey) {
      res.status(500).json({ success: false, message: 'SEPAY_MERCHANT_ID/SEPAY_SECRET_KEY is missing' });
      return;
    }

    const {
      orderInvoiceNumber,
      orderAmount,
      currency,
      orderDescription,
      successUrl,
      errorUrl,
      cancelUrl,
      transferReference
    } = req.body || {};

    if (!orderInvoiceNumber || !orderAmount || !successUrl || !errorUrl || !cancelUrl) {
      res.status(400).json({ success: false, message: 'Missing required checkout fields' });
      return;
    }

    const checkoutUrl = SEPAY_CHECKOUT_URL;
    const formFields = {
      merchant_id: merchantId,
      payment_method: 'BANK_TRANSFER',
      order_invoice_number: String(orderInvoiceNumber),
      order_amount: Number(orderAmount),
      currency: currency || 'VND',
      order_description: orderDescription || `Thanh toan don hang ${orderInvoiceNumber}`,
      success_url: String(successUrl),
      error_url: String(errorUrl),
      cancel_url: String(cancelUrl),
      return_url: String(successUrl),
      transfer_reference: String(transferReference || orderInvoiceNumber)
    };

    res.json({
      success: true,
      checkoutUrl,
      formFields
    });
  } catch (error) {
    res.status(500).json({ success: false, message: error?.message || 'Failed to create SePay checkout session' });
  }
});

app.post('/api/sepay/webhook', async (req, res) => {
  try {
    const payload = req.body || {};

    const transferReference =
      payload.transferReference ||
      payload.transfer_reference ||
      payload.order_invoice_number ||
      payload.orderCode ||
      '';

    const statusRaw = (payload.status || payload.payment_status || payload.state || '').toString().toUpperCase();
    const status = normalizeStatus(statusRaw);

    const paidAmount =
      Number(payload.paidAmount ?? payload.amount_paid ?? payload.order_amount ?? 0) || 0;

    if (!transferReference || !status) {
      res.status(400).json({ success: false, message: 'Unsupported webhook payload' });
      return;
    }

    const normalized = {
      transferReference,
      status,
      paidAmount,
      transactionId: String(payload.transactionId || payload.transaction_id || payload.id || ''),
      eventId: String(payload.eventId || payload.event_id || payload.id || crypto.randomUUID())
    };

    if (!javaWebhookSecret) {
      res.status(500).json({ success: false, message: 'SEPAY_WEBHOOK_SHARED_SECRET is missing' });
      return;
    }

    const body = JSON.stringify(normalized);
    const timestamp = Math.floor(Date.now() / 1000).toString();
    const signature = signBody(timestamp, body, javaWebhookSecret);

    const javaResp = await fetch(javaWebhookUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'X-Timestamp': timestamp,
        'X-Signature': signature,
        'X-Idempotency-Key': normalized.eventId
      },
      body
    });

    if (!javaResp.ok) {
      const text = await javaResp.text();
      res.status(502).json({ success: false, message: `Java webhook failed: ${javaResp.status} ${text}` });
      return;
    }

    res.json({ success: true });
  } catch (error) {
    res.status(500).json({ success: false, message: error?.message || 'Webhook forwarding failed' });
  }
});

app.listen(port, () => {
  console.log(`SePay sidecar is running on http://localhost:${port}`);
});

function normalizeStatus(status) {
  if (!status) {
    return '';
  }
  if (['SUCCESS', 'PAID', 'COMPLETED'].includes(status)) {
    return 'SUCCESS';
  }
  if (['FAILED', 'ERROR'].includes(status)) {
    return 'FAILED';
  }
  if (['CANCEL', 'CANCELLED'].includes(status)) {
    return 'CANCELLED';
  }
  if (['EXPIRED', 'TIMEOUT'].includes(status)) {
    return 'EXPIRED';
  }
  return '';
}

function signBody(timestamp, body, secret) {
  return crypto
    .createHmac('sha256', secret)
    .update(`${timestamp}.${body}`)
    .digest('hex');
}
