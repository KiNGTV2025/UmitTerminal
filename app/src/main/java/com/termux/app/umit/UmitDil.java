package com.termux.app.umit;

import android.app.Activity;
import android.content.Context;

import androidx.appcompat.app.AlertDialog;

/** Arayüz dili. Anahtar Türkçe metindir; çevirisi olmayan metin Türkçe kalır. */
public final class UmitDil {

    private UmitDil() {}

    private static final String[] KODLAR = {"tr", "en", "zh", "hi", "es", "ar", "fr", "bn", "pt", "ru", "de"};
    private static final String[] ADLAR = {"Türkçe", "English", "中文", "हिन्दी", "Español", "العربية",
        "Français", "বাংলা", "Português", "Русский", "Deutsch"};
    private static int secili;

    // tr|en|zh|hi|es|ar|fr|bn|pt|ru|de
    private static final String[] TABLO = {
        "Merkez|Hub|中心|केंद्र|Centro|المركز|Centre|কেন্দ্র|Central|Центр|Zentrale",
        "PY Aç|Open PY|打开 PY|PY खोलें|Abrir PY|فتح PY|Ouvrir PY|PY খুলুন|Abrir PY|Открыть PY|PY öffnen",
        "Favoriler|Favorites|收藏|पसंदीदा|Favoritos|المفضلة|Favoris|পছন্দ|Favoritos|Избранное|Favoriten",
        "Dosyalar|Files|文件|फ़ाइलें|Archivos|الملفات|Fichiers|ফাইল|Arquivos|Файлы|Dateien",
        "Görünüm|Appearance|外观|रूप|Apariencia|المظهر|Apparence|চেহারা|Aparência|Вид|Aussehen",
        "Kurulum|Setup|安装|सेटअप|Instalación|الإعداد|Installation|সেটআপ|Instalação|Установка|Einrichtung",
        "Paketler|Packages|软件包|पैकेज|Paquetes|الحزم|Paquets|প্যাকেজ|Pacotes|Пакеты|Pakete",
        "Komutlar|Commands|命令|कमांड|Comandos|الأوامر|Commandes|কমান্ড|Comandos|Команды|Befehle",
        "Git ve ağ|Git & network|Git 与网络|Git और नेटवर्क|Git y red|Git والشبكة|Git et réseau|Git ও নেটওয়ার্ক|Git e rede|Git и сеть|Git & Netzwerk",
        "Sistem|System|系统|सिस्टम|Sistema|النظام|Système|সিস্টেম|Sistema|Система|System",
        "Tema|Theme|主题|थीम|Tema|السمة|Thème|থিম|Tema|Тема|Design",
        "Yazı tipi|Font|字体|फ़ॉन्ट|Fuente|الخط|Police|ফন্ট|Fonte|Шрифт|Schriftart",
        "Klavye üstü tuşlar (ESC, CTRL…)|Extra keys (ESC, CTRL…)|扩展按键 (ESC, CTRL…)|अतिरिक्त कुंजियाँ (ESC, CTRL…)|Teclas extra (ESC, CTRL…)|مفاتيح إضافية (ESC, CTRL…)|Touches spéciales (ESC, CTRL…)|অতিরিক্ত কী (ESC, CTRL…)|Teclas extras (ESC, CTRL…)|Доп. клавиши (ESC, CTRL…)|Zusatztasten (ESC, CTRL…)",
        "Kapat|Close|关闭|बंद करें|Cerrar|إغلاق|Fermer|বন্ধ|Fechar|Закрыть|Schließen",
        "Geri|Back|返回|वापस|Atrás|رجوع|Retour|পিছনে|Voltar|Назад|Zurück",
        "Güncellemeyi denetle|Check for updates|检查更新|अपडेट जाँचें|Buscar actualizaciones|التحقق من التحديثات|Vérifier les mises à jour|আপডেট দেখুন|Verificar atualizações|Проверить обновления|Nach Updates suchen",
        "Güncelle|Update|更新|अपडेट करें|Actualizar|تحديث|Mettre à jour|আপডেট|Atualizar|Обновить|Aktualisieren",
        "Sonra|Later|稍后|बाद में|Más tarde|لاحقًا|Plus tard|পরে|Depois|Позже|Später",
        "İptal|Cancel|取消|रद्द करें|Cancelar|إلغاء|Annuler|বাতিল|Cancelar|Отмена|Abbrechen",
        "Tekrar dene|Retry|重试|फिर कोशिश करें|Reintentar|إعادة المحاولة|Réessayer|আবার চেষ্টা|Tentar de novo|Повторить|Erneut versuchen",
        "Tarayıcıdan indir|Download in browser|用浏览器下载|ब्राउज़र से डाउनलोड|Descargar en el navegador|تنزيل بالمتصفح|Télécharger via le navigateur|ব্রাউজারে ডাউনলোড|Baixar no navegador|Скачать в браузере|Im Browser laden",
        "Yeni sürüm indiriliyor|Downloading new version|正在下载新版本|नया संस्करण डाउनलोड हो रहा है|Descargando nueva versión|جارٍ تنزيل الإصدار الجديد|Téléchargement de la nouvelle version|নতুন সংস্করণ ডাউনলোড হচ্ছে|Baixando nova versão|Загрузка новой версии|Neue Version wird geladen",
        "Yeni sürüm var|New version available|有新版本|नया संस्करण उपलब्ध है|Nueva versión disponible|يتوفر إصدار جديد|Nouvelle version disponible|নতুন সংস্করণ আছে|Nova versão disponível|Доступна новая версия|Neue Version verfügbar",
        "İndirilen|Downloaded|已下载|डाउनलोड हुआ|Descargado|تم تنزيله|Téléchargé|ডাউনলোড হয়েছে|Baixado|Загружено|Geladen",
        "Hız|Speed|速度|गति|Velocidad|السرعة|Vitesse|গতি|Velocidade|Скорость|Tempo",
        "Kalan süre|Time left|剩余时间|शेष समय|Tiempo restante|الوقت المتبقي|Temps restant|বাকি সময়|Tempo restante|Осталось|Restzeit",
        "İzin ver|Allow|授权|अनुमति दें|Permitir|السماح|Autoriser|অনুমতি দিন|Permitir|Разрешить|Erlauben",
    };

    public static void yukle(Context c) {
        String kod = c.getSharedPreferences("umit_dil", Context.MODE_PRIVATE).getString("kod", "tr");
        for (int i = 0; i < KODLAR.length; i++)
            if (KODLAR[i].equals(kod)) secili = i;
    }

    public static String c(String tr) {
        if (secili > 0)
            for (String satir : TABLO) {
                String[] p = satir.split("\\|");
                if (p[0].equals(tr)) return p[secili];
            }
        return tr;
    }

    static void sec(Activity a) {
        UmitTema.goster(new AlertDialog.Builder(a)
            .setTitle("Dil / Language")
            .setSingleChoiceItems(ADLAR, secili, (d, i) -> {
                a.getSharedPreferences("umit_dil", Context.MODE_PRIVATE).edit().putString("kod", KODLAR[i]).apply();
                secili = i;
                d.dismiss();
                a.recreate();
            }));
    }
}
