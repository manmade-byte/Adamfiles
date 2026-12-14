/**
 * Elbe Menswear EPOS - Server-side Inactive Customer Background Worker & API
 * Endpoint: /api/check-inactive-customers
 * 
 * Automatically detects customers who have not made a purchase in >30 days
 * with winBackSent = false, triggers a branded VIP win-back email with unspent
 * loyalty points balance via Resend / SendGrid API, and updates winBackSent = true.
 */

const SENDER_EMAIL = 'Elbemenswear@gmail.com';
const SENDER_NAME = 'Elbe Menswear Sunbury';
const EMAIL_SUBJECT = 'We miss you! You have unspent rewards waiting.';
const INACTIVITY_THRESHOLD_DAYS = 30;

function generateEmailHtml(customer) {
  return `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body { font-family: 'Helvetica Neue', Arial, sans-serif; background-color: #121212; color: #FFFFFF; margin: 0; padding: 20px; }
    .card { background-color: #1E1E1E; border: 1px solid #D4AF37; border-radius: 12px; max-width: 540px; margin: 0 auto; padding: 30px; }
    .header { text-align: center; border-bottom: 1px solid #333333; padding-bottom: 20px; margin-bottom: 25px; }
    .logo-text { font-size: 26px; font-weight: bold; letter-spacing: 3px; color: #D4AF37; margin: 0; }
    .sub-text { font-size: 11px; letter-spacing: 2px; color: #A0A0A0; text-transform: uppercase; margin-top: 5px; }
    .greeting { font-size: 20px; font-weight: 600; color: #FFFFFF; margin-bottom: 15px; }
    .message { font-size: 15px; line-height: 1.6; color: #CCCCCC; margin-bottom: 25px; }
    .points-box { background: linear-gradient(135deg, #2A220F, #1E1E1E); border: 1px solid #D4AF37; border-radius: 8px; padding: 20px; text-align: center; margin-bottom: 25px; }
    .points-num { font-size: 34px; font-weight: bold; color: #D4AF37; }
    .points-label { font-size: 12px; color: #E0E0E0; text-transform: uppercase; letter-spacing: 1.5px; }
    .cta-btn { display: inline-block; background-color: #D4AF37; color: #121212; font-weight: bold; text-decoration: none; padding: 14px 28px; border-radius: 6px; font-size: 14px; letter-spacing: 1px; text-transform: uppercase; }
    .footer { text-align: center; font-size: 12px; color: #777777; margin-top: 30px; border-top: 1px solid #292929; padding-top: 15px; }
  </style>
</head>
<body>
  <div class="card">
    <div class="header">
      <h1 class="logo-text">ELBE MENSWEAR</h1>
      <p class="sub-text">Bespoke Tailoring • Tuxedos • Luxury Formalwear</p>
    </div>
    <div class="greeting">Dear ${customer.name || 'Valued Client'},</div>
    <div class="message">
      We noticed it has been over a month since your last visit to our boutique. You have exclusive loyalty rewards waiting in your account!
    </div>
    <div class="points-box">
      <div class="points-num">${customer.loyaltyPoints || 0} PTS</div>
      <div class="points-label">Available Reward Points (${customer.loyaltyTier || 'VIP Member'})</div>
    </div>
    <p class="message" style="text-align: center;">
      Redeem your points against your next suit rental, bespoke tailoring consultation, or dry cleaning service.
    </p>
    <div style="text-align: center; margin: 30px 0;">
      <a href="mailto:${SENDER_EMAIL}?subject=VIP%20Appointment%20Booking" class="cta-btn">Book VIP Fitting</a>
    </div>
    <div class="footer">
      <strong>ELBE MENSWEAR SUNBURY</strong><br>
      4 Avenue Parade, Sunbury on Thames, TW16 5HS<br>
      Tel: 01932 781900 • Email: ${SENDER_EMAIL}
    </div>
  </div>
</body>
</html>`;
}

async function sendEmailApi(customer, apiKey) {
  const emailHtml = generateEmailHtml(customer);
  const emailText = `Dear ${customer.name},\n\nWe miss you at Elbe Menswear! You have ${customer.loyaltyPoints || 0} unspent loyalty points.\n\nVisit us at 4 Avenue Parade, Sunbury on Thames, TW16 5HS or contact us at ${SENDER_EMAIL} to book your appointment.\n\nWarm regards,\nElbe Menswear Sunbury`;

  if (!apiKey || apiKey === 'MY_EMAIL_API_KEY') {
    console.log(`[SIMULATED EMAIL] Dispatched to ${customer.email} (${customer.loyaltyPoints} PTS)`);
    return { success: true, simulated: true, id: `sim_${Date.now()}` };
  }

  // Resend API
  if (apiKey.startsWith('re_')) {
    const res = await fetch('https://api.resend.com/emails', {
      method: 'POST',
      headers: {
        'Authorization': `Bearer ${apiKey}`,
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({
        from: `${SENDER_NAME} <${SENDER_EMAIL}>`,
        to: [customer.email],
        subject: EMAIL_SUBJECT,
        html: emailHtml,
        text: emailText
      })
    });
    const data = await res.json();
    return { success: res.ok, data };
  }

  // SendGrid API
  const res = await fetch('https://api.sendgrid.com/v3/mail/send', {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${apiKey}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      personalizations: [{
        to: [{ email: customer.email, name: customer.name }],
        subject: EMAIL_SUBJECT
      }],
      from: { email: SENDER_EMAIL, name: SENDER_NAME },
      reply_to: { email: SENDER_EMAIL, name: SENDER_NAME },
      content: [
        { type: 'text/plain', value: emailText },
        { type: 'text/html', value: emailHtml }
      ]
    })
  });

  return { success: res.status >= 200 && res.status < 300, status: res.status };
}

/**
 * Main handler for /api/check-inactive-customers
 */
async function handleCheckInactiveCustomers(req, res, customerCollection) {
  try {
    const now = Date.now();
    const thresholdMillis = (req?.query?.days || INACTIVITY_THRESHOLD_DAYS) * 24 * 60 * 60 * 1000;
    const apiKey = process.env.EMAIL_API_KEY || '';

    // If customerCollection / Firestore is passed:
    let customersToProcess = [];
    if (customerCollection && typeof customerCollection.where === 'function') {
      const cutoffDate = new Date(now - thresholdMillis);
      const snapshot = await customerCollection
        .where('winBackSent', '==', false)
        .where('lastPurchaseDate', '<=', cutoffDate)
        .get();
      snapshot.forEach(doc => {
        customersToProcess.push({ id: doc.id, ...doc.data() });
      });
    } else if (Array.isArray(req?.body?.customers)) {
      customersToProcess = req.body.customers.filter(c => {
        const lastPurchase = c.lastPurchaseTimestamp || (c.lastPurchaseDate ? new Date(c.lastPurchaseDate).getTime() : 0);
        return (now - lastPurchase) >= thresholdMillis && !c.winBackSent;
      });
    }

    const results = [];
    for (const customer of customersToProcess) {
      if (!customer.email) continue;
      const sendResult = await sendEmailApi(customer, apiKey);
      if (sendResult.success) {
        // Update database record winBackSent = true
        if (customerCollection && customer.id) {
          await customerCollection.doc(customer.id).update({
            winBackSent: true,
            lastEmailSentTimestamp: Date.now()
          });
        }
        results.push({
          customerId: customer.id,
          customerName: customer.name,
          email: customer.email,
          loyaltyPoints: customer.loyaltyPoints,
          status: 'SUCCESS',
          simulated: sendResult.simulated || false
        });
      } else {
        results.push({
          customerId: customer.id,
          customerName: customer.name,
          email: customer.email,
          status: 'FAILED',
          error: sendResult
        });
      }
    }

    const payload = {
      success: true,
      timestamp: new Date().toISOString(),
      thresholdDays: req?.query?.days || INACTIVITY_THRESHOLD_DAYS,
      totalInactiveFound: customersToProcess.length,
      emailsSentCount: results.filter(r => r.status === 'SUCCESS').length,
      details: results
    };

    if (res && typeof res.json === 'function') {
      return res.json(payload);
    }
    return payload;
  } catch (error) {
    console.error('Error checking inactive customers:', error);
    if (res && typeof res.status === 'function') {
      return res.status(500).json({ success: false, error: error.message });
    }
    throw error;
  }
}

module.exports = {
  handleCheckInactiveCustomers,
  sendEmailApi,
  generateEmailHtml
};
