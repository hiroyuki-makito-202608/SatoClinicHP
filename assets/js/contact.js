"use strict";

const contactForm = document.querySelector("[data-contact-form]");
const apiBaseUrl = window.location.protocol === "file:" ? "http://127.0.0.1:8081" : window.location.origin;

if (contactForm) {
  const status = contactForm.querySelector("[data-contact-status]");
  const submitButton = contactForm.querySelector("button[type=submit]");

  contactForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    status.textContent = "送信しています…";
    submitButton.disabled = true;

    const formData = new FormData(contactForm);
    const payload = Object.fromEntries(formData.entries());

    try {
      const response = await fetch(`${apiBaseUrl}/api/contact`, {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify(payload)
      });
      if (!response.ok) throw new Error("送信できませんでした。時間をおいて再度お試しください。");
      const result = await response.json();
      if (!result.notificationSent) {
        status.textContent = "この環境ではメール通知を停止しているため、お問い合わせは送信されていません。お電話でお問い合わせください。";
        return;
      }
      contactForm.reset();
      status.textContent = "お問い合わせメールを送信しました。";
    } catch {
      status.textContent = "送信できませんでした。開発サーバーとMailpitの起動状態をご確認ください。";
    } finally {
      submitButton.disabled = false;
    }
  });
}
