import { formatDateTime, formatInr } from './format.js';

export function downloadBookingReceipt(booking) {
  const lines = [
    '================================================',
    'AgriSync - Official Rental Booking Receipt',
    '================================================',
    `Reference Number : ${booking.referenceNumber}`,
    `Status           : ${booking.status}`,
    `Farmer           : ${booking.farmerName}`,
    `Machinery Owner  : ${booking.ownerName}`,
    `Machinery        : ${booking.machineryName} (${booking.categoryName})`,
    `Farm Location    : ${booking.farmAddress}`,
    `Scheduled Start  : ${formatDateTime(booking.startTime)}`,
    `Scheduled End    : ${formatDateTime(booking.endTime)}`,
    '------------------------------------------------',
    `Pricing Mode     : ${booking.pricingTypeSnapshot} @ ${formatInr(booking.unitPriceSnapshot)}`,
    `Base Rental Cost : ${formatInr(booking.baseCost)}`,
    `Distance         : ${booking.distanceKm} km${booking.distanceIsApproximate ? ' (straight-line approximation)' : ' (road)'}`,
    `Transport Mode   : ${booking.transportBillingModeSnapshot} (${booking.billableDistanceKm} billable km @ ${formatInr(booking.transportRatePerKmSnapshot)}/km)`,
    `Transport Cost   : ${formatInr(booking.transportCost)}`,
    `Additional Chgs  : ${formatInr(booking.additionalCharges)}`,
    `TOTAL CONFIRMED  : ${formatInr(booking.totalCost)}`,
    '------------------------------------------------',
    `Operator         : ${booking.operatorIncludedSnapshot ? 'Included (Owner provides)' : 'Not included (Farmer arranges)'}`,
    `Fuel             : ${booking.fuelIncludedSnapshot ? 'Included (Owner provides)' : 'Not included (Farmer arranges)'}`,
    `Payment Method   : ${booking.paymentMethod} (Simulated / Cash on Service)`,
    `Payment Status   : ${booking.payment?.status || 'PENDING'}`,
    `Transaction Ref  : ${booking.payment?.transactionReference || '—'}`,
    '================================================',
  ];
  const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `${booking.referenceNumber}-receipt.txt`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
