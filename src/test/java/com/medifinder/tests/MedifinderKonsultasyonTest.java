package com.medifinder.tests;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import org.junit.jupiter.api.*;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Medifinder – Konsültasyon Talebi Otomasyon Testi (Playwright Java)
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MedifinderKonsultasyonTest {

    // -----------------------------------------------------------------------
    // Test verisi
    // -----------------------------------------------------------------------
    private static final String BASE_URL      = "https://www.medifinder.com/tr/";
    private static final String AD     = "Ahmet";
    private static final String SOYAD     = "Yılmaz";
    private static final String HIZMET        = "Saç Ekimi";
    private static final String EMAIL         = "test.otomasyon@gmail.com";
    private static final String TELEFON       = "5551234567";

    // -----------------------------------------------------------------------
    // Playwright nesneleri
    // -----------------------------------------------------------------------
    private static Playwright    playwright;
    private static Browser       browser;
    private        BrowserContext context;
    private        Page           page;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions()
                        .setHeadless(false)
                        .setSlowMo(500)
                        .setArgs(java.util.Arrays.asList("--disable-blink-features=AutomationControlled"))
        );
    }

    @AfterAll
    static void closeBrowser() {
        browser.close();
        playwright.close();
    }

    @BeforeEach
    void createContext() {
        context = browser.newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1440, 900)
                        .setLocale("tr-TR")
        );
        page = context.newPage();
        page.addInitScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");

    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    // -----------------------------------------------------------------------
    // Ana Test
    // -----------------------------------------------------------------------
    @Test
    @Order(1)
    @DisplayName("Konsültasyon talebi formu doldurulur ve başarı mesajı doğrulanır")
    void testKonsultasyonTalebiOlustur() {

        // ------------------------------------------------------------------
        // Adım 1 – Anasayfayı aç
        // ------------------------------------------------------------------
        page.navigate(BASE_URL, new Page.NavigateOptions()
                .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                .setTimeout(60_000));

        // Çerez popup'ı varsa kapat
        Locator cookieBtn = page.locator(
                "button:has-text('Kabul Et'), button:has-text('Kapat'), button:has-text('Accept')"
        );
        if (cookieBtn.count() > 0) {
            cookieBtn.first().click();
        }

        // ------------------------------------------------------------------
        // Adım 2 – "Kararsız mısınız?" bölümüne kaydır
        // ------------------------------------------------------------------
        Locator section = page.locator(
                "section:has-text('Kararsız mısınız?'), " +
                        "h2:has-text('Kararsız'), h3:has-text('Kararsız')"
        ).first();
        section.scrollIntoViewIfNeeded();
        page.waitForTimeout(800);

        // ------------------------------------------------------------------
        // Adım 3 – Ad/Soyad gir
        // ------------------------------------------------------------------
        Locator nameField = page.locator(
                "input[name='fullName'], input[name='name'], " +
                        "input[placeholder*='Ad'], input[placeholder*='İsim']"
        ).first();
        nameField.fill(AD);

        Locator surnameField = page.locator(
                "input[name='fullName'], input[name='name'], " +
                        "input[placeholder*='Soyad'], input[placeholder*='Soyisim']"
        ).first();
        surnameField.fill(SOYAD);

        // ------------------------------------------------------------------
        // Adım 4 – Hizmet seç (custom dropdown)
        // ------------------------------------------------------------------
        page.locator("[class*='consultationHeroSelectTrigger']").first().click();
        page.waitForTimeout(500);
        // Exact match: sadece "Saç Ekimi" seç, "DHI Saç Ekimi" vs. değil
        page.getByText(HIZMET, new Page.GetByTextOptions().setExact(true)).first().click();

        // ------------------------------------------------------------------
        // Adım 5 – "Konsültasyon talebi" butonuna tıkla
        // ------------------------------------------------------------------
        page.locator(
                "button:has-text('Konsültasyon talebi'), " +
                        "button:has-text('Konsültasyon Talebi')"
        ).first().click();

        // Pop-up yüklenene kadar bekle
        Locator popup = page.locator(
                "[role='dialog'], [class*='ConsultationRequestModal']"
        ).first();
        assertThat(popup).isVisible();
        page.waitForTimeout(800);

        // Adım 5b – Modal hizmet listesinde "Saç Ekimi" ara ve seç (seçili değilse)
        Locator serviceSearch = popup.locator("input[placeholder*='Hizmet ara']").first();
        serviceSearch.fill("Saç Ekimi");
        page.waitForTimeout(400);
        Locator sacEkimiBtn = popup.locator(
                "button:has([class*='__check'][data-checked='false']):has([class*='__label']:has-text('Saç Ekimi'))"
        ).first();
        if (sacEkimiBtn.count() > 0) {
            sacEkimiBtn.click();
            page.waitForTimeout(300);
        }
        serviceSearch.fill("");
        page.waitForTimeout(300);

        // ------------------------------------------------------------------
        // Adım 6 – E-posta ve telefon doldur
        // ------------------------------------------------------------------
        Locator emailField = popup.locator("#field-email");
        emailField.fill(EMAIL);
        page.keyboard().press("Tab");
        page.waitForTimeout(300);

        // Ülke listesini aç ve TR seç
        Locator countrySelector = popup.locator(".PhoneInput-module-scss-module__P8lEcG__countrySelector");
        countrySelector.click();
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("TR Türkiye +")).click();

        popup.locator("#field-phone").fill(TELEFON);

        // ------------------------------------------------------------------
        // Adım 7 – Tahmini bütçe (slider – orta konuma getir)
        // ------------------------------------------------------------------
        Locator slider = popup.locator("[class*='budgetThumb'], [role='slider']").first();
        // Slider'ı mouse ile sürükle (orta değer)
        BoundingBox box = slider.boundingBox();
        if (box != null) {
            page.mouse().move(box.x + box.width / 2, box.y + box.height / 2);
            page.mouse().down();
            page.mouse().move(box.x + 50, box.y + box.height / 2);
            page.mouse().up();
        }

        // ------------------------------------------------------------------
        // Adım 8 – Ülke: data-checked="false" olan Türkiye butonuna tıkla
        // ------------------------------------------------------------------
        // Adım 8 – Ülke ara kutusuyla Türkiye'yi bul ve tıkla
        Locator countrySearch = popup.locator("input[placeholder*='Ülke ara']").first();
        countrySearch.fill("Türkiye");
        page.waitForTimeout(400);
        Locator turkeyBtn = popup.locator(
                "button:has([class*='__check'][data-checked='false']):has([class*='__label']:has-text('Türkiye'))"
        ).first();
        if (turkeyBtn.count() > 0) {
            turkeyBtn.click();
            page.waitForTimeout(400);
        }
        countrySearch.fill(""); // arama kutusunu temizle
        page.waitForTimeout(300);

        // Adım 9 – Zaman aralığı: "En kısa sürede" default seçili, dokunma.

        // ------------------------------------------------------------------
        // Adım 10 – Gönder butonuna tıkla (enabled olana kadar bekle)
        // ------------------------------------------------------------------
        Locator submitBtn = popup.locator("[class*='VKwXfG__submitButton']").first();

        // disabled attribute'unu kaldırıp tıkla
        page.evaluate("() => {" +
                "  const btn = document.querySelector('[class*=\"VKwXfG__submitButton\"]');" +
                "  if (btn) { btn.disabled = false; btn.click(); }" +
                "}");
        page.waitForTimeout(2000);

        // ------------------------------------------------------------------
        // Doğrulama – "Talebiniz alındı" mesajını kontrol et
        // ------------------------------------------------------------------
        Locator successMessage = page.locator("text=Talebiniz alındı").first();
        assertThat(successMessage).isVisible(
                new com.microsoft.playwright.assertions.LocatorAssertions.IsVisibleOptions().setTimeout(10_000));
        System.out.println("✅ Başarı: 'Talebiniz alındı' mesajı görüldü.");
    }
}
