"use strict";

const contactForm = document.querySelector("[data-contact-form]");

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
      const response = await fetch("http://127.0.0.1:8081/api/contact", {
        method: "POST",
        headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify(payload)
      });
      if (!response.ok) throw new Error("送信に失敗しました。");
      contactForm.reset();
      status.textContent = "お問い合わせを受け付けました。";
    } catch {
      status.textContent = "送信できませんでした。開発サーバーとMailpitの起動状態をご確認ください。";
    } finally {
      submitButton.disabled = false;
    }
  });
}
