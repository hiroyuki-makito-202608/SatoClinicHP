"use strict";

const menuButton = document.querySelector(".menu-toggle");
const navigation = document.querySelector(".global-nav");

if (menuButton && navigation) {
  menuButton.addEventListener("click", () => {
    const isOpen = menuButton.getAttribute("aria-expanded") === "true";
    menuButton.setAttribute("aria-expanded", String(!isOpen));
    navigation.classList.toggle("is-open", !isOpen);
  });

  navigation.querySelectorAll("a").forEach((link) => {
    link.addEventListener("click", () => {
      menuButton.setAttribute("aria-expanded", "false");
      navigation.classList.remove("is-open");
    });
  });

  window.addEventListener("resize", () => {
    if (window.innerWidth > 1100) {
      menuButton.setAttribute("aria-expanded", "false");
      navigation.classList.remove("is-open");
    }
  });
}

const newsSummary = document.querySelector("[data-news-summary]");
const newsArchive = document.querySelector("[data-news-archive]");

if (newsSummary || newsArchive) {
  const apiBaseUrl = window.location.protocol === "file:" ? "http://127.0.0.1:8081" : window.location.origin;
  const announcementsUrl = `${apiBaseUrl}/api/news`;
  const formatDate = (value) => {
    const [year, month, day] = value.split("-").map(Number);
    return new Intl.DateTimeFormat("ja-JP").format(new Date(year, month - 1, day));
  };
  const element = (tag, className, text) => {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
  };

  fetch(announcementsUrl)
    .then((response) => {
      if (!response.ok) throw new Error("お知らせを取得できませんでした。");
      return response.json();
    })
    .then((items) => {
      if (newsSummary) {
        newsSummary.replaceChildren();
        if (items.length === 0) {
          newsSummary.append(element("p", "news-loading", "現在、お知らせはありません。"));
        }
        items.forEach((item) => {
          const article = element("article", "news-item");
          article.id = `news-summary-${item.id}`;
          article.append(element("span", "news-date", formatDate(item.announcementDate)));
          const content = document.createElement("div");
          content.append(element("h3", "", item.title), element("p", "", item.body));
          const details = element("a", "small-button", "詳細はこちら");
          details.href = `./news.html#news-${item.id}`;
          article.append(content, details);
          newsSummary.append(article);
        });
      }

      if (newsArchive) {
        newsArchive.replaceChildren();
        if (items.length === 0) {
          newsArchive.append(element("p", "news-loading", "現在、お知らせはありません。"));
        }
        items.forEach((item) => {
          const article = element("article");
          article.id = `news-${item.id}`;
          article.append(
            element("div", "news-date", `発表日 ${formatDate(item.announcementDate)}`),
            element("h3", "", item.title),
            element("p", "", item.body),
            element("p", "news-updated", `更新日 ${formatDate(item.updatedAt.slice(0, 10))}`)
          );
          newsArchive.append(article);
        });
      }
    })
    .catch(() => {
      const message = "お知らせを読み込めませんでした。時間をおいて再度ご確認ください。";
      if (newsSummary) newsSummary.replaceChildren(element("p", "news-loading", message));
      if (newsArchive) newsArchive.replaceChildren(element("p", "news-loading", message));
    });
}

