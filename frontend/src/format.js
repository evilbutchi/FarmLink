export const money = (n) => '₱' + Number(n).toLocaleString('en-PH', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

export const CATEGORIES = {
  VEGETABLES: 'Vegetables',
  FRUITS: 'Fruits',
  GRAINS: 'Grains',
  HERBS: 'Herbs',
  DAIRY_EGGS: 'Dairy & eggs',
  OTHER: 'Other',
}

export const STATUS_LABEL = {
  PLACED: 'Placed',
  CONFIRMED: 'Confirmed',
  READY: 'Ready',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

export const PAYMENT_LABEL = {
  UNPAID: 'Unpaid',
  PENDING: 'Payment pending',
  PAID: 'Paid',
}
