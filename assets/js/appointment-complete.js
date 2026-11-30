(() => {
  const storageKey = 'satoclinic.lastAppointment';
  const params = new URLSearchParams(window.location.search);
  let confirmation;
  try {
    const stored = sessionStorage.getItem(storageKey);
    if (stored) confirmation = JSON.parse(stored);
    sessionStorage.removeItem(storageKey);
  } catch { /* Use the short-lived query fallback for local-file browsers. */ }
  if (!confirmation && params.has('bookingNumber')) {
    confirmation = Object.fromEntries(params.entries());
  }
  try { window.history.replaceState(null, '', window.location.pathname); } catch { /* Local files may not allow history updates. */ }

  const content = document.querySelector('[data-confirmation]');
  const notification = document.querySelector('[data-notification-status]');
  if (!confirmation || !confirmation.bookingNumber) {
    notification.textContent = '予約番号を表示できません。予約ページから予約内容をご確認ください。';
    return;
  }
  const typeLabels = {
    INTERNAL_MEDICINE: '内科診療（一般／生活習慣病／消化器系／呼吸器系）',
    CHECKUP_AND_TESTS: '健康診断・各種検査',
    SMOKING_CESSATION: '禁煙外来',
    VACCINATION: '予防接種'
  };
  const dateLabel = (value) => {
    const [year, month, day] = value.split('-').map(Number);
    return new Intl.DateTimeFormat('ja-JP', { dateStyle: 'full', timeZone: 'Asia/Tokyo' })
      .format(new Date(Date.UTC(year, month - 1, day, 12)));
  };
  const timeLabel = (value) => value.slice(0, 5);
  for (const [label, value] of [
    ['予約番号', confirmation.bookingNumber],
    ['診療内容', typeLabels[confirmation.appointmentType] || '診療内容'],
    ['予約日時', `${dateLabel(confirmation.date)} ${timeLabel(confirmation.startTime)}〜${timeLabel(confirmation.endTime)}`]
  ]) {
    const row = document.createElement('p');
    row.textContent = `${label}：${value}`;
    content.append(row);
  }
  const notificationSent = confirmation.notificationSent !== false && confirmation.notificationSent !== 'false';
  const mailNotificationsEnabled = confirmation.mailNotificationsEnabled !== false && confirmation.mailNotificationsEnabled !== 'false';
  notification.textContent = !notificationSent && !mailNotificationsEnabled
    ? '予約は確定しました。Render公開環境では院内通知メールを停止しています。'
    : !notificationSent
      ? '予約は確定しましたが、院内通知メールを送信できませんでした。開発環境のMailpitをご確認ください。'
    : '予約内容をご確認ください。';
})();
