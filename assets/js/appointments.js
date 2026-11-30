(() => {
  const apiBaseUrl = window.location.protocol === 'file:' ? 'http://127.0.0.1:8081' : window.location.origin;
  const API = `${apiBaseUrl}/api/appointments`;
  const createForm = document.querySelector('[data-create-form]');
  const lookupForm = document.querySelector('[data-lookup-form]');
  const slotInput = document.querySelector('#booking-slot');
  const slotTables = document.querySelector('[data-slot-tables]');
  const slotSelection = document.querySelector('[data-slot-selection]');
  const createStatus = document.querySelector('[data-create-status]');
  const manageStatus = document.querySelector('[data-manage-status]');
  const details = document.querySelector('[data-booking-details]');
  let availability = [];
  let activeIdentity = null;

  const dateLabel = (value) => {
    const [year, month, day] = value.split('-').map(Number);
    return new Intl.DateTimeFormat('ja-JP', { dateStyle: 'full', timeZone: 'Asia/Tokyo' })
      .format(new Date(Date.UTC(year, month - 1, day, 12)));
  };
  const timeLabel = (value) => value.slice(0, 5);
  const appointmentTypeLabel = (value) => ({
    INTERNAL_MEDICINE: '内科診療（一般／生活習慣病／消化器系／呼吸器系）',
    CHECKUP_AND_TESTS: '健康診断・各種検査',
    SMOKING_CESSATION: '禁煙外来',
    VACCINATION: '予防接種'
  })[value] || '診療内容';
  const setStatus = (element, message, kind = '') => {
    element.textContent = message;
    element.dataset.kind = kind;
  };
  const selectSlot = (value) => {
    slotInput.value = value;
    const [date, startTime] = value.split('|');
    const slot = availability.find((day) => day.date === date)?.slots.find((item) => item.startTime === startTime);
    slotSelection.textContent = slot
      ? `選択中：${dateLabel(date)} ${timeLabel(slot.startTime)}〜${timeLabel(slot.endTime)}`
      : '日時を選択してください。';
    slotTables.querySelectorAll('.slot-day').forEach((day) => {
      const containsSelection = [...day.querySelectorAll('[data-slot-value]')]
        .some((button) => button.dataset.slotValue === value);
      day.open = Boolean(value && containsSelection);
    });
    slotTables.querySelectorAll('[data-slot-value]').forEach((button) => {
      button.setAttribute('aria-pressed', String(button.dataset.slotValue === value));
    });
  };
  const request = async (path, body) => {
    let response;
    try {
      response = await fetch(`${API}${path}`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body)
      });
    } catch {
      throw new Error('バックエンドに接続できません。起動状態とネットワーク接続を確認してください。');
    }
    if (!response.ok) {
      if (response.status === 409) throw new Error('この枠は予約済みです。空き枠を再読み込みしてください。');
      if (response.status === 404) throw new Error('予約が見つかりません。予約番号と電話番号をご確認ください。');
      if (response.status === 400) throw new Error('入力内容または予約日時をご確認ください。');
      throw new Error(`バックエンドからHTTP ${response.status}が返されました。時間をおいて再度お試しください。`);
    }
    return response.json();
  };
  const refreshAvailability = async (selectedValue = slotInput.value) => {
    const response = await fetch(`${API}/slots`);
    if (!response.ok) throw new Error('空き枠を取得できませんでした。');
    availability = await response.json();
    slotTables.replaceChildren();
    for (const day of availability) {
      const daySection = document.createElement('details');
      daySection.className = 'slot-day';
      daySection.dataset.date = day.date;
      const heading = document.createElement('summary');
      const availableCount = day.slots.filter((slot) => slot.available).length;
      heading.textContent = `${dateLabel(day.date)}（空き ${availableCount}／${day.slots.length} 枠）`;
      daySection.append(heading);
      daySection.addEventListener('toggle', () => {
        if (daySection.open) {
          if (slotInput.value && !slotInput.value.startsWith(`${daySection.dataset.date}|`)) {
            slotInput.value = '';
            slotSelection.textContent = '日時を選択してください。';
            slotTables.querySelectorAll('[data-slot-value]').forEach((button) => button.setAttribute('aria-pressed', 'false'));
          }
          slotTables.querySelectorAll('.slot-day[open]').forEach((otherDay) => {
            if (otherDay !== daySection) otherDay.open = false;
          });
        }
      });
      if (!day.slots.length) {
        const closed = document.createElement('p');
        closed.textContent = 'この日の予約枠はありません。';
        daySection.append(closed);
        slotTables.append(daySection);
        continue;
      }
      const wrap = document.createElement('div');
      wrap.className = 'slot-table-wrap';
      const table = document.createElement('table');
      table.className = 'slot-table';
      const thead = document.createElement('thead');
      const headerRow = document.createElement('tr');
      for (const label of ['時間', '状況', '選択']) {
        const th = document.createElement('th'); th.scope = 'col'; th.textContent = label; headerRow.append(th);
      }
      thead.append(headerRow);
      const tbody = document.createElement('tbody');
      for (const slot of day.slots) {
        const row = document.createElement('tr');
        const time = document.createElement('td');
        time.textContent = `${timeLabel(slot.startTime)}〜${timeLabel(slot.endTime)}`;
        const statusCell = document.createElement('td');
        const status = document.createElement('span');
        status.className = `slot-status ${slot.available ? 'is-available' : 'is-booked'}`;
        status.textContent = slot.available ? '空き' : '予約済';
        statusCell.append(status);
        const actionCell = document.createElement('td');
        const button = document.createElement('button');
        button.type = 'button'; button.className = 'slot-action';
        button.textContent = slot.available ? 'この枠を選ぶ' : '予約済';
        button.disabled = !slot.available;
        const value = `${day.date}|${slot.startTime}`;
        if (slot.available) {
          button.dataset.slotValue = value;
          button.setAttribute('aria-pressed', 'false');
          button.addEventListener('click', () => selectSlot(value));
        }
        actionCell.append(button);
        row.append(time, statusCell, actionCell);
        tbody.append(row);
      }
      table.append(thead, tbody); wrap.append(table); daySection.append(wrap); slotTables.append(daySection);
    }
    const remainsAvailable = selectedValue && availability.some((day) =>
      day.slots.some((slot) => `${day.date}|${slot.startTime}` === selectedValue && slot.available));
    selectSlot(remainsAvailable ? selectedValue : '');
  };
  const announceNotification = (result, action) => result.notificationSent === false
    ? `${action}は完了しました。院内通知を送信できませんでした。開発環境のMailpitをご確認ください。`
    : `${action}が完了しました。`;
  const renderDetails = (booking, identity) => {
    activeIdentity = identity;
    details.replaceChildren();
    details.hidden = false;
    const result = document.createElement('div');
    result.className = 'booking-result';
    const heading = document.createElement('h3');
    heading.textContent = '予約内容';
    const number = document.createElement('p');
    number.append('予約番号：');
    const badge = document.createElement('span');
    badge.className = 'booking-number';
    badge.textContent = booking.bookingNumber;
    number.append(badge);
    const when = document.createElement('p');
    when.textContent = `${dateLabel(booking.date)} ${timeLabel(booking.startTime)}〜${timeLabel(booking.endTime)}`;
    const type = document.createElement('p');
    type.textContent = `診療内容：${appointmentTypeLabel(booking.appointmentType)}`;
    result.append(heading, number, type, when);
    details.append(result);

    const actions = document.createElement('div');
    actions.className = 'manage-actions';
    const changeForm = document.createElement('form');
    const label = document.createElement('label');
    label.textContent = '変更後の日時';
    const select = document.createElement('select');
    select.required = true;
    select.setAttribute('aria-label', '変更後の日時');
    for (const day of availability) {
      const slots = day.slots.filter((slot) => slot.available && !(day.date === booking.date && slot.startTime === booking.startTime));
      if (!slots.length) continue;
      const group = document.createElement('optgroup');
      group.label = dateLabel(day.date);
      for (const slot of slots) {
        const option = document.createElement('option');
        option.value = `${day.date}|${slot.startTime}`;
        option.textContent = `${timeLabel(slot.startTime)}〜${timeLabel(slot.endTime)}`;
        group.append(option);
      }
      select.append(group);
    }
    if (!select.options.length) {
      const option = document.createElement('option'); option.value = ''; option.textContent = '変更可能な空き枠がありません'; select.append(option); select.disabled = true;
    }
    const changeButton = document.createElement('button');
    changeButton.className = 'small-button'; changeButton.textContent = 'この日時に変更'; changeButton.disabled = select.disabled;
    changeForm.append(label, select, changeButton);
    changeForm.addEventListener('submit', async (event) => {
      event.preventDefault();
      const [date, startTime] = select.value.split('|');
      try {
        const updated = await request('/manage/change', { ...identity, date, startTime });
        await refreshAvailability();
        renderDetails(updated, identity);
        setStatus(manageStatus, announceNotification(updated, '予約変更'), 'success');
      } catch (error) { setStatus(manageStatus, error.message, 'error'); }
    });
    const cancelForm = document.createElement('form');
    const cancelButton = document.createElement('button');
    cancelButton.type = 'submit'; cancelButton.className = 'small-button cancel-button'; cancelButton.textContent = '予約をキャンセル';
    cancelForm.append(cancelButton);
    cancelForm.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!window.confirm('この予約をキャンセルします。よろしいですか？')) return;
      try {
        const cancelled = await request('/manage/cancel', identity);
        details.hidden = true; activeIdentity = null;
        await refreshAvailability();
        setStatus(manageStatus, announceNotification(cancelled, '予約キャンセル'), 'success');
      } catch (error) { setStatus(manageStatus, error.message, 'error'); }
    });
    actions.append(changeForm, cancelForm);
    details.append(actions);
  };

  refreshAvailability().catch((error) => {
    slotTables.textContent = 'バックエンド起動後に再読み込みしてください。';
    setStatus(createStatus, error.message, 'error');
  });
  createForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    const data = new FormData(createForm);
    if (!slotInput.value) {
      setStatus(createStatus, '予約枠一覧から空き枠を選択してください。', 'error');
      return;
    }
    const [date, startTime] = String(data.get('slot')).split('|');
    try {
      const result = await request('', { name: data.get('name'), phone: data.get('phone'), email: data.get('email') || null, appointmentType: data.get('appointmentType'), date, startTime });
      const confirmation = {
        bookingNumber: result.bookingNumber,
        appointmentType: result.appointmentType,
        date: result.date,
        startTime: result.startTime,
        endTime: result.endTime,
        notificationSent: result.notificationSent,
        mailNotificationsEnabled: result.mailNotificationsEnabled
      };
      try {
        sessionStorage.setItem('satoclinic.lastAppointment', JSON.stringify(confirmation));
        window.location.assign('./appointment-complete.html');
      } catch {
        window.location.assign(`./appointment-complete.html?${new URLSearchParams(confirmation)}`);
      }
    } catch (error) { setStatus(createStatus, error.message, 'error'); }
  });
  lookupForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    const data = new FormData(lookupForm);
    const identity = { bookingNumber: data.get('bookingNumber').trim().toUpperCase(), phone: data.get('phone') };
    try {
      const result = await request('/manage/lookup', identity);
      await refreshAvailability();
      renderDetails(result, identity);
      setStatus(manageStatus, '予約を確認しました。', 'success');
    } catch (error) { details.hidden = true; setStatus(manageStatus, error.message, 'error'); }
  });
})();
