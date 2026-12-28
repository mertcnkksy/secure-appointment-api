# Deney protokolü

Bu belge, zafiyetli sürüm yazılmadan ve hiçbir araç çalıştırılmadan önce hazırlandı. Sonradan
yapılan her değişiklik son bölümdeki tabloya gerekçesiyle eklenir.

## 1. Araştırma sorusu

Otomatik araçlar bir REST API'deki hangi zafiyetleri yakalıyor, hangileri için elle yazılmış test
gerekiyor?

- **S1:** Semgrep ve ZAP, bilerek eklenen hatalardan hangilerini bildiriyor?
- **S2:** Aynı araçlar güvenli sürümde kaç yanlış alarm veriyor?
- **S3:** Güvenlik önlemleri p95 gecikmeyi ve hata oranını ne kadar değiştiriyor?

## 2. Karşılaştırılan sürümler

| Sürüm | Modül | Adres |
|---|---|---|
| Güvenli | `secure-api` | `127.0.0.1:8080` |
| Zafiyetli | `vulnerable-api` | `127.0.0.1:8081` |

İki sürüm aynı kütüphane sürümlerini ve aynı uç noktaları kullanır. Tek ek uç nokta, Z9 için
zafiyetli sürümde unutulmuş gibi bırakılan `/api/v0/appointments` adresidir. Zafiyetli sürüm yalnızca
yerel adreste, ayrı bir veritabanıyla ve sentetik verilerle çalışır.

## 3. Bilerek eklenen hatalar

| No | Risk | Hata | CWE |
|---|---|---|---|
| Z1 | API1 | Randevu, sahibi kontrol edilmeden okunur | CWE-639 |
| Z2 | API2 | Token imzası doğrulanmaz | CWE-347 |
| Z3 | API3 | İstemci randevunun sahibini belirleyebilir | CWE-915 |
| Z4a | API4 | Sayfa boyutu sınırsızdır | CWE-770 |
| Z4b | API4 | Giriş denemesi sınırsızdır | CWE-307 |
| Z5 | API5 | Yönetici sayfası her kullanıcıya açıktır | CWE-862 |
| Z6 | SQL injection | Arama metni sorguya birleştirilerek eklenir | CWE-89 |
| Z7 | Günlük sızıntısı | Reddedilen parola günlüğe yazılır | CWE-532 |
| Z8a | API8 | Hata yanıtı iç ayrıntıları gösterir | CWE-209 |
| Z8b | API8 | Her kaynağa CORS izni verilir | CWE-942 |
| Z9 | API9 | Eski uç nokta kimlik doğrulaması olmadan açıktır | CWE-306 |

Risk numaraları OWASP API Security Top 10 (2023) listesinden alınmıştır.

**Kapsam dışı bırakılanlar:** API6 (hassas iş akışları), API7 (SSRF) ve API10 (güvenilmeyen API
kullanımı). Uygulama dış adreslere istek göndermiyor ve otomasyondan zarar görecek bir iş akışı
içermiyor. Bu riskleri göstermek için eklenecek özellikler iki sürümün karşılaştırılmasını bozardı.

## 4. Araçlar

| Araç | Sürüm | Ayar |
|---|---|---|
| Semgrep | 1.190.0 | `p/default`, `p/java`, `p/owasp-top-ten` kural setleri |
| ZAP | 2.17.1 | `zap-api-scan.py`, OpenAPI tanımı, tek kullanıcının geçerli token'ı |
| k6 | 2.4.0 | 6. bölümdeki senaryo |
| Kendi testlerimiz | Depodaki sürüm | `scripts/check-api.sh` |

- Araçlara projeye özel kural veya betik eklenmez.
- Her araç iki sürüme aynı ayarla uygulanır.
- Çalıştırma tarihi, imaj özeti ve ham çıktılar `docs/experiments/` klasöründe saklanır.
- Kontrol betiği, zafiyetli sürüm yazılmadan önce dondurulur.

## 5. Sınıflandırma

Her araç ve her hata için aşağıdaki sonuçlardan biri yazılır:

| Sonuç | Ölçüt |
|---|---|
| Yakaladı | Bulgu, hatanın yerini (dosya veya uç nokta) ve türünü doğru gösterir |
| Kısmen | Bulgu doğru yeri gösterir ama türünü yanlış veya çok genel tanımlar |
| Kaçırdı | Hatayla ilgili bulgu yoktur |
| Uygulanamaz | Araç bu tür hatayı tasarımı gereği göremez, gerekçesi yazılır |

"Uygulanamaz" sonuçları, yakalama oranında "Kaçırdı" ile birlikte sayılır ve ayrıca belirtilir.

Güvenli sürümdeki her bulgu elle incelenir ve "gerçek sorun" veya "yanlış alarm" olarak etiketlenir.
Gerçek bir sorun çıkarsa gizlenmez, raporda yazılır ve düzeltilir.

## 6. Gecikme ölçümü

- **İşlemler:** giriş, randevu oluşturma, tek randevu okuma, listeleme.
- **Yük:** 10 sanal kullanıcı, 30 saniye ısınma, 60 saniye ölçüm. Isınma sonuçlara katılmaz.
- **Tekrar:** Her sürüm 5 kez ölçülür. Sürümler dönüşümlü çalıştırılır.
- **Ölçütler:** p95 gecikme ve hata oranı. Beş tekrarın ortancası, en düşüğü ve en yükseği yazılır.
- **Ortam:** Bilgisayar şarja takılıdır, başka ağır uygulama açık değildir, veritabanı her ölçümden
  önce aynı sentetik verilerle doldurulur.

## 7. Geçerliliği sınırlayan etkenler

- Hataları ve kontrol betiğini aynı kişi hazırladı. Betiğin bu hataları yakalaması beklenen bir
  sonuçtur, araçlara karşı bir üstünlük kanıtı sayılmaz.
- 11 hata ve tek bir uygulama var. Sonuçlar diğer projelere genellenemez, istatistiksel anlamlılık
  iddia edilmez.
- Hatalar yalın biçimde eklendi. Gerçek projelerdeki daha dolaylı hatalarda sonuç değişebilir.
- Araçlar varsayılan ayarlarla çalıştırılır. Özel kurallarla daha fazla hata yakalayabilirler.
- Sınıflandırmayı tek kişi yapar. Ham çıktılar, başkalarının denetleyebilmesi için depoda tutulur.
- Gecikme tek bir bilgisayarda ölçülür. Farklar, hangi önlemden kaynaklandığını tek başına göstermez.

## 8. Değişiklikler

| Tarih | Değişiklik | Gerekçe |
|---|---|---|
| 2026-12-28 | İlk sürüm | – |
