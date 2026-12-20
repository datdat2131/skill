# AstraxSkillWeapon

Plugin Minecraft Java (Paper 1.21.x, Java 21) giúp **ép kỹ năng trực tiếp vào vũ khí**. Mọi hiệu ứng được dựng từ
**BlockDisplay / ItemDisplay** (vật thể 3D thật, không dùng Particle), có chuyển động, xoay, va chạm và tan vỡ tự nhiên.
Giao diện và thông báo theo phong cách **xanh dương – trắng** của Astrax.

## Tính năng

- Ép nhiều kỹ năng lên một vũ khí (kiếm, rìu, cung, nỏ, đinh ba, chùy...). Dữ liệu nằm ngay trên vật phẩm (PersistentDataContainer).
- Nâng cấp, tháo, thay thế kỹ năng bằng lệnh quản trị hoặc giao diện `/asw menu`.
- Độ hiếm (Phổ Thông → Thần Thoại) ảnh hưởng sát thương, hồi chiêu và chi phí.
- **Giao diện tiếng Việt có dấu**: toàn bộ thông báo, mô tả, lore. Mỗi kỹ năng có mô tả hào hùng và câu thoại (`tagline`) riêng trong `skills.yml`.
- **Lore vũ khí**: hiện tên kỹ năng, độ hiếm, phím, cấp (sao), sát thương, hồi chiêu và tầm đánh.
- **Tiêu đề lớn** tên kỹ năng mỗi lần ra chiêu (`ui.cast-title`) và thông báo kết liễu cho người chơi xung quanh (`finisher.announce-radius`).
- **Vòng ma pháp** xoay dưới chân và tinh thể bay xoắn ốc mỗi lần ra chiêu (`effects.cast-circle`, không tính vào giới hạn hiệu ứng).
- **Sóng xung kích + cột sáng** (3D, không Particle) tại điểm va chạm của mọi kỹ năng (`effects.impact-flair`); Sky Slash có thêm 2 vệt trăng liềm theo sau, Dragon Wrath có gai lưng.
- **Hiệu ứng to hơn**: `effects.size-multiplier` (mặc định 1.3) phóng to mọi kỹ năng; sóng xung kích 2 lớp, cột sáng cao hơn có mảnh pha lê xoay quanh.
- **Cấp càng cao hiệu ứng càng lớn**: mỗi cấp tăng kích thước thêm `effects.level-scale` (mặc định 7%).
- Phím kích hoạt: chuột phải, Shift + chuột phải, phím F (đổi tay), phím Q (vứt đồ), Shift + chuột trái. Bật/tắt từng phím trong `config.yml`.
- Hồi chiêu lưu qua lần thoát/vào server, thanh hồi chiêu trên action bar.
- Cấu hình sát thương, tầm, bán kính, thời gian tồn tại, knockback, màu phát sáng, vật liệu mô hình, âm thanh cho từng kỹ năng.
- Tối ưu: một scheduler duy nhất cho mọi hiệu ứng, nội suy phía client, giới hạn entity theo hiệu ứng / người chơi / toàn server, tự dọn khi tắt plugin.
- **Hiệu ứng kết liễu** (3 kiểu, chọn bằng `finisher.style`, mặc định ngẫu nhiên): `BLADE_RING` (sáu lưỡi kiếm hội tụ, cột sáng, tinh thể vỡ), `DRAGON` (rồng năng lượng xoắn ốc bay thẳng lên trời rồi vỡ thành mưa mảnh sáng), `ASCENSION` (đôi cánh thiên thần, trụ pha lê, kiếm bay quanh, linh hồn thăng thiên). Phát khi một kỹ năng hạ gục người chơi. Chỉnh trong mục `finisher` của `config.yml`, quyền `asw.finisher`.
- **Sách kỹ năng**: `/asw givebook`, kéo sách vào vũ khí trong túi đồ để ép/nâng cấp; menu `/asw books`. Mỗi kỹ năng có hiệu ứng kết liễu riêng (6 kiểu), xem thử bằng `/asw finisher`.
- **Boss** (`bosses.yml`): boss tung chính các kỹ năng theo pha máu, thanh máu, mô hình 3D (cánh, quang hào hoặc toàn thân bằng Display Entity), phần thưởng sách kỹ năng. Tạo bằng `/asw boss spawn <id>`, vật phẩm triệu hồi `/asw boss give <người> <id>`, hoặc tự động xuất hiện (`boss.auto-spawn` trong `config.yml`).
- **Hiệu ứng màu mè**: mỗi lần ra chiêu có ấn chữ sao 8 cánh dưới chân và xoắn ốc pha lê hai sắc (`effects.cast-flair`), điểm va chạm bùng chùm tia sao; mỗi kỹ năng có màu phụ riêng `visual.accent-color`.
- **Boss nâng cấp**: ấn chữ chạy dưới chân, cảnh báo vòng đỏ trước mỗi chiêu, nhảy đè (`leap`), triệu hồi hầu cận theo pha (`minions`), nổi điên sau `enrage-seconds`; có 5 boss mẫu.
- **Thức Tỉnh**: kỹ năng đạt cấp tối đa có hiệu ứng to hơn (`effects.awakened-scale`), ấn chữ lớn, cột sáng và chùm tia sao khổng lồ.
- **Combo**: dùng 2 kỹ năng khác nhau liên tiếp trong 5 giây để nổ combo (Song Kích → Tam Tấu → Vạn Kiếm Quy Tông), có buff và tiêu đề; chỉnh trong mục `combo` của `config.yml`.
- **Kỹ năng riêng của boss** (`boss-only: true`, không ép được vào vũ khí): `abyss_maw` (hố đen), `doom_meteor_storm` (mưa thiên thạch có vòng cảnh báo), `dread_roar` (ba đợt sóng gầm). Có thêm boss **Vực Thẳm Chúa Tể** và **Thần Khổng Lồ Diệt Thế** (tổng 7 boss).
- **8 kỹ năng tối thượng – Astrax Final Collection** (mỗi skill một hoạt ảnh riêng, nhiều lớp mô hình 3D, hiệu ứng môi trường, rung màn hình, âm thanh độc quyền, tự dọn vật thể): `cuu_long_than_phat` (Cửu Long Thần Phạt, DIVINE), `van_kiem_thien_khai` (Vạn Kiếm Thiên Khải, DIVINE), `nhat_thuc_vinh_hang` (Nhật Thực Vĩnh Hằng, MYTHIC), `phuong_hoang_than_gioi` (Phượng Hoàng Thần Giới, MYTHIC), `van_co_thoi_khong` (Vạn Cổ Thời Không, MYTHIC) `tinh_ha_sup_do` (Tinh Hà Sụp Đổ, DIVINE), `hai_than_thon_thien` (Hải Thần Thôn Thiên, DIVINE) và `astra_ultimate` (ASTRA ULTIMATE – Khởi Nguyên Vạn Giới, SECRET_DIVINE, `secret: true`: không thể mua, chỉ nhận qua chuỗi thử thách hạ 14 boss để triệu hồi AST RAX và nhận sách từ boss này). Ra chiêu không còn hiện chữ giữa màn hình.
- API + sự kiện để plugin vũ khí khác tích hợp.

## 18 kỹ năng mẫu

| ID | Kỹ năng | Mô tả |
|---|---|---|
| `sky_slash` | Sky Slash | Kiếm năng lượng khổng lồ hiện ra, chém xuống và phóng sóng kiếm hình lưỡi liềm xuyên mục tiêu. |
| `earth_breaker` | Earth Breaker | Dãy cột đá trồi lên từ mặt đất theo hướng nhắm, hất tung mục tiêu rồi vỡ vụn. |
| `frost_prison` | Frost Prison | Vòng tinh thể băng mọc quanh mục tiêu, làm chậm, giữ trong lồng và nổ tung khi hết giờ. |
| `dragon_wrath` | Dragon Wrath | Đầu rồng năng lượng có thân uốn lượn lao về phía trước, nghiền nát mọi thứ. |
| `meteor_fall` | Meteor Fall | Thiên thạch (kèm vệt đuôi) rơi xuống điểm nhắm, tạo sóng xung kích. Không phá block. |
| `void_orb` | Void Orb | Quả cầu bóng tối hút mục tiêu vào tâm, gây sát thương theo nhịp rồi sụp đổ. |
| `blade_storm` | Blade Storm | Vòng kiếm năng lượng khổng lồ xoay quanh bạn như bão tạp, xé nát kẻ địch rồi bung nổ. |
| `phoenix_descent` | Phoenix Descent | Phượng hoàng băng sải cánh khổng lồ (vỗ cánh thật, đuôi xòe) lao vút theo cung vòng, cuốn phăng tất cả. |
| `celestial_rain` | Celestial Rain | Mưa giáo năng lượng từ trời đâm xuống vùng đất, kết thúc bằng một thanh kiếm thiên thể khổng lồ. |
| `thunder_judgment` | Thunder Judgment | Vòng phong ấn hiện ra, tia sét khối ziczac giáng xuống cùng bốn tia phụ. Không gây cháy. |
| `titan_fist` | Titan Fist | Nắm đấm băng khổng lồ giáng từ trời xuống, đập nát mặt đất và trào gai băng lan tỏa, làm chậm kẻ địch. |
| `nova_beam` | Nova Beam | Tích tụ ngôi sao ba vòng quay rồi bắn tia năng lượng khổng lồ bám theo hướng nhìn. |
| `cyclone` | Cyclone | Lốc xoáy nhiều tầng quay ngược chiều nhau, cuốn kẻ địch lên không và tiến về phía trước. |
| `thunder_chain` | Thunder Chain | Tia sét nhảy chuỗi giữa các kẻ địch, mỗi nhịp là một tia sét gấp khúc 3D. |
| `tidal_wave` | Tidal Wave | Bức tường sóng khổng lồ cuốn về phía trước, đỉnh sóng có bọt trắng. |
| `prism_lance` | Prism Lance | Ngọn thương pha lê xuyên thấu, vỡ thành mưa gai tinh thể. |
| `phantom_dash` | Phantom Dash | Lao đi để lại bóng ảnh hình người, kết thúc bằng nhát chém chữ X. |
| `holy_aegis` | Holy Aegis | Vòng thuẫn thánh quang xoay quanh thân, hấp thụ sát thương và hất văng kẻ địch. |

## Yêu cầu

- Java 21, Maven 3.8+ (để build)
- Server **Paper 1.21.x** (hoặc fork như Purpur). Spigot thuần **không** được hỗ trợ vì plugin dùng Paper API.
- Kết nối mạng lần đầu build để Maven tải `paper-api` từ `repo.papermc.io`.

## Build file JAR

```bash
git clone <repo> AstraxSkillWeapon   # hoặc giải nén thư mục dự án
cd AstraxSkillWeapon
mvn clean package
```

File kết quả: `target/AstraxSkillWeapon-1.0.0.jar`.

Đổi phiên bản API biên dịch trong `pom.xml` (thuộc tính `paper.version`) nếu cần, ví dụ `1.21.8-R0.1-SNAPSHOT`.

## Cài đặt

1. Dừng server, chép `AstraxSkillWeapon-1.0.0.jar` vào thư mục `plugins/`.
2. Khởi động server. Plugin tạo `plugins/AstraxSkillWeapon/` gồm `config.yml`, `skills.yml`, `messages.yml`, `playerdata/`.
3. Chỉnh cấu hình rồi chạy `/asw reload` (không cần restart).
4. Thử: cầm một thanh kiếm, gõ `/asw give <tên bạn> sky_slash 3`, sau đó nhấp chuột phải.

## Lệnh

| Lệnh | Quyền | Mô tả |
|---|---|---|
| `/asw help` | `asw.help` | Xem hướng dẫn |
| `/asw list` | `asw.list` | Danh sách kỹ năng |
| `/asw info [người chơi]` | `asw.info` | Kỹ năng trên vũ khí đang cầm |
| `/asw menu` | `asw.menu` | Giao diện ép / nâng cấp / tháo bằng cấp kinh nghiệm |
| `/asw give <người chơi> <kỹ năng> [cấp]` | `asw.give` | Ép kỹ năng vào vũ khí đang cầm |
| `/asw remove <người chơi> <kỹ năng>` | `asw.remove` | Tháo kỹ năng |
| `/asw upgrade <người chơi> <kỹ năng>` | `asw.upgrade` | Nâng lên 1 cấp |
| `/asw replace <người chơi> <cũ> <mới>` | `asw.replace` | Thay kỹ năng, giữ cấp và phím nếu hợp lệ |
| `/asw reload` | `asw.reload` | Tải lại cấu hình |

Quyền khác: `asw.admin` (tất cả, mặc định OP), `asw.use` (dùng kỹ năng, mặc định mọi người), `asw.bypass.cooldown`.
Mỗi kỹ năng có thể yêu cầu quyền riêng bằng khóa `permission:` trong `skills.yml`.

## Cấu hình

- `config.yml`: loại vũ khí hợp lệ, số kỹ năng tối đa, bật/tắt phím, giới hạn hiệu ứng, độ hiếm, chi phí GUI, thời gian tự lưu.
- `skills.yml`: mọi chỉ số kỹ năng. Mỗi chỉ số `X` có thêm `X-per-level` (cộng thêm mỗi cấp). Thời gian tính bằng giây, khoảng cách bằng block.
- `messages.yml`: toàn bộ thông báo. Hỗ trợ `&` và hex `&#RRGGBB`.

Nếu phím mặc định của kỹ năng đã bị kỹ năng khác trên cùng vũ khí chiếm, plugin tự gán phím trống đầu tiên theo `weapons.trigger-order`.

## API cho plugin khác

Thêm `softdepend: [AstraxSkillWeapon]` (hoặc `depend`) vào `plugin.yml`, và đưa JAR vào classpath với phạm vi `provided`.

```java
AstraxSkillAPI api = AstraxSkillAPI.get();
if (api != null) {
    ItemStack sword = api.imbue(myItem, "sky_slash", 3);   // null nếu không ép được
    int level = api.getLevel(sword, "sky_slash");
    api.cast(player, "frost_prison", 2, true);               // kích hoạt trực tiếp, có hồi chiêu
}
```

Tự viết kỹ năng riêng:

```java
public final class MySkill implements Skill {
    public String id() { return "my_skill"; }
    public boolean cast(CastContext ctx) {
        // ctx.player(), ctx.level(), ctx.damage(), ctx.range(), ctx.radius()...
        return true; // true = đã dùng (bắt đầu hồi chiêu)
    }
}

YamlConfiguration cfg = new YamlConfiguration();
cfg.set("display-name", "&bMy Skill");
cfg.set("rarity", "RARE");
cfg.set("max-level", 3);
cfg.set("cooldown", 8.0);
cfg.set("damage", 6.0);
api.registerSkill(new MySkill(), cfg);
```

Sự kiện `SkillCastEvent` (có thể huy) phát ra trước mỗi lần dùng kỹ năng.

Để dựng hiệu ứng 3D, dùng `Model`, `Part`, `ActiveEffect`, `Combat`, `ShatterEffect` trong gói `effect`
(xem các kỹ năng mẫu trong `skill/impl`). Đăng ký hiệu ứng bằng `plugin.effects().run(effect)`.

## Hệ thống Boss RPG (15 boss)

Cấu hình trong `bosses.yml`; dữ liệu người chơi lưu ở `bosses-data.yml`. Mô hình boss hoàn toàn bằng Block/Item Display (không Particle): người, rồng (thân bám theo vết di chuyển, cánh vỗ), cây cổ thụ (mặt quái vật, rễ, tán lá), pha lê (lõi, vòng ma pháp, mảnh bay).

| Cấp | Boss |
|---|---|
| World Boss | Hắc Cốt Ma Vương, Dung Nham Cự Nhân, Cổ Long Băng Giá, Cổ Thụ Hủy Diệt |
| Huyền Thoại | Hắc Long Đế Vương, Thiên Sứ Sa Ngã, Chiến Thần Bất Diệt, Hư Không Thôn Phệ |
| Thần Thánh | Astra Dragon – Long Thần, Vô Cực Tử Thần, Thời Không Chi Thần, Nhật Diệu Thần Hoàng |
| Bí Mật | Hỗn Mang Long Đế, Thực Thể Sáng Thế |
| Cuối Cùng | AST RAX – Đấng Khởi Nguyên |

Cơ chế: nhiều pha theo % máu, **thức tỉnh** (`awaken: true`: đổi mô hình, to hơn, mạnh hơn), thanh máu, **nhạc riêng** (`music`), thông báo toàn server cho boss cấp cao, phần thưởng theo đóng góp (sách kỹ năng + vật phẩm `rewards.items`), **phần thưởng hạ đầu tiên** (`first-kill`), **sách sinh vật** (`/asw bestiary`, boss chưa gặp hiện `???`), **lịch hồi sinh** (`respawn-minutes` + `/asw boss setspawn <id>`).

AST RAX có `requires` toàn bộ 14 boss còn lại: người chơi phải từng hạ hết mới dùng được vật phẩm triệu hồi (admin dùng `/asw boss spawn` không bị chặn) và không tự xuất hiện. Boss nhiều hơn 1000 máu dùng hệ số giảm sát thương để tổng máu đúng cấu hình (giới hạn máu của máy chủ).

**Skill boss nâng cấp:** mỗi pha có `combo-chance` (ra thêm chiêu nối tiếp), `level-bonus` (tăng cấp skill), `ultimate` + `ultimate-interval` (tuyệt chiêu báo trước ~2,3 giây bằng ấn đỏ, boss phát sáng, cảnh báo chat; sát thương ×1,4, phạm vi ×1,15); boss có `minion-skills` để quái nhỏ cũng ra chiêu. Boss cấp cao dùng 6 skill tối thượng làm tuyệt chiêu, AST RAX có 3 tuyệt chiêu theo pha.

Chất lượng đồ họa: `boss.quality` trong `config.yml` = `HIGH` / `MEDIUM` / `LOW`.

## Hiệu năng

- Một task lặp duy nhất (mặc định 2 tick) cập nhật mọi hiệu ứng; client tự nội suy chuyển động và xoay.
- Giới hạn trong `config.yml` mục `effects`: `max-total-displays`, `max-displays-per-effect`, `max-active-effects-per-player`.
- Display Entity không lưu xuống đĩa (`persistent=false`) và có tag `asw_fx`; plugin tự quét dọn lúc bật/tắt.
- Mảnh vỡ dùng lại chính entity của mô hình, không tạo thêm.

## Ghi chú

- Kỹ năng gây sát thương qua `LivingEntity#damage(amount, owner)`, nên các plugin bảo vệ (WorldGuard...) hoạt động bình thường nếu chúng lắng nghe `EntityDamageByEntityEvent`.
- Plugin không phá hay thay đổi block của thế giới.
- Kỹ năng gắn với vật phẩm, nên thả / trao đổi / cất rương vũ khí vẫn giữ nguyên kỹ năng.

## Kỹ năng riêng của Boss (boss-only)
Sáu kỹ năng chỉ boss mới dùng (`boss-only: true`, chỉnh trong `skills.yml`): **Ma Cốt Vạn Kiếm**, **Dung Nham Phun Trào**, **Băng Long Tuyết Bão**, **Cổ Thụ Cuồng Rễ**, **Hư Không Cổng Triều**, **Thiên Sứ Sa Ngã Vũ**. Mỗi boss trong `bosses.yml` đã được thêm các kỹ năng này (kèm kỹ năng Divine) vào từng pha; chỉnh danh sách `skills` của pha để đổi.

## GUI quản trị (`/asw admin`, quyền `asw.admin`)
Chỉnh mọi thứ ngay trong game, không cần mở file config. Mọi chỉnh sửa lưu vào `gui-overrides.yml` (file `skills.yml` / `bosses.yml` giữ nguyên chú thích) và áp dụng ngay.
- **Chỉnh Skill**: sát thương, hồi chiêu, tầm, bán kính, thời lượng, hất lùi, cấp tối đa, bật/tắt. Chuột trái +, chuột phải −, Shift = bước lớn. Nút "Chế độ" đổi giữa giá trị gốc và mức tăng mỗi cấp. Có bảng chỉ số theo cấp và nút thử skill.
- **Chỉnh Boss**: máu, sát thương, kích thước, tốc độ, giáp, nhân sát thương/cỡ skill, tầm ra chiêu, nổi điên, hồi sinh, trọng số, kinh nghiệm; mỗi pha chỉnh nhịp ra chiêu, tỉ lệ nối chiêu (chuột giữa), cộng cấp skill (phím Q); sửa danh sách skill từng pha và tuyệt chiêu.
- **Đồ Boss nhanh**: bấm vào vật phẩm trong túi (hoặc "Thêm món đang cầm") để thêm vào đồ rơi, giữ nguyên tên/mô tả/hiệu ứng sáng; chỉnh tỉ lệ rơi, số lượng, xóa, lấy thử; đổi giữa đồ rơi thường và đồ hạ lần đầu.
- Trong danh sách boss: Shift+trái lấy vật phẩm triệu hồi, Shift+phải triệu hồi tại chỗ.
- Muốn khôi phục: nút "Khôi phục mặc định" hoặc xóa mục trong `gui-overrides.yml`.

## Boss ngầu hơn (`boss.upgrade` trong config.yml)
- **Sóng xung kích** khi chuyển pha: hất lùi và làm chậm người chơi quanh boss.
- **Chuỗi chiêu liên hoàn**: từ pha 2, cứ vài lần ra chiêu boss phát sáng rồi ra liên tiếp nhiều skill khác nhau, cộng cấp.
- **Dịch chuyển** ra sau lưng người chơi đứng xa, rồi ra chiêu ngay.

## Skill tự làm & chỉnh chỉ số mở rộng (GUI `/asw admin`)
- **Nhân bản skill**: trong màn hình sửa skill bấm "Nhân bản thành skill tự làm", hoặc ở danh sách skill bấm "+ Tạo skill tự làm", hoặc ở màn hình skill của một pha boss bấm "+ Tạo skill tự làm cho pha" (tự gán vào pha, dạng boss-only). Skill mới dùng cùng hiệu ứng 3D của skill mẫu nhưng có id, tên, chỉ số, màu, bộ khối, độ hiếm riêng (lưu trong `gui-overrides.yml`, mục `custom-skills`). Xóa bằng Shift+bấm nút TNT.
- **Chỉnh thêm cho skill**: cỡ hiệu ứng, màu phát sáng/phụ, bộ khối 3D, độ hiếm, số đòn (nếu skill có), bật/tắt boss-only, đổi tên bằng chat.
- **Chỉnh thêm cho boss**: kháng hất lùi, tầm đuổi theo, tự xuất hiện bật/tắt, màu thanh máu.

## Combat VFX – hiệu ứng đường chém (`/asw vfx`, quyền `asw.vfx` mặc định cho mọi người)
Mỗi lần vung kiếm / rìu / đinh ba / chùy (hoặc vũ khí đã ép kỹ năng) xuất hiện **đường chém 3D** bằng Display Entity (BlockDisplay, tuỳ chọn ItemDisplay), **không dùng particle**. Đường chém nằm trong mặt phẳng theo hướng nhìn và góc vung, quét ra theo nhịp vung, đuôi thu nhỏ dần rồi tự biến mất; tâm bám theo người chơi.
- **Kiểu chém**: Crescent Slash, Cross Slash, Phantom Arc, Divine Impact, Elemental Slash và 7 kiểu bảng màu riêng:
  - **Thiên Hà Trảm** – xanh tím, sao và bụi sáng chạy dọc quỹ đạo chém.
  - **Huyết Nguyệt Trảm** – lưỡi liềm đỏ thẫm, phía sau có bóng trăng máu mờ.
  - **Không Gian Liệt Trảm** – xanh đen, không gian nứt và tách thành nhiều mảnh.
  - **Long Hồn Kiếm Ảnh** – vàng kim, rồng bay dọc đường chém và để lại dư ảnh.
  - **Thiên Lôi Phá Không** – xanh điện, đường kiếm uốn lượn như tia sét, nhiều vết nứt ánh sáng dọc quỹ đạo.
  - **Bạch Hổ Nguyệt Trảm** – lưỡi trăng khuyết trắng bạc, bóng hổ trắng (mô hình hổ chạy) lao vụt qua đường chém.
  - **Hỗn Mang Diệt Trảm** – tím đen pha đỏ, không gian xoáy quanh lưỡi kiếm rồi bùng thành một vệt chém khổng lồ.
- **Nguyên tố** (Hỏa, Băng, Lôi, Phong, Thổ, Hư Vô, Thánh): mỗi nguyên tố có màu, bộ khối 3D, hoạt ảnh riêng (tàn lửa, mảnh băng, tia sét, vệt gió, đá rơi, xoáy hút, sao sáng) và âm thanh riêng. Chế độ TỰ ĐỘNG lấy theo kỹ năng ép trên vũ khí, nếu không có thì theo chất liệu vũ khí.
- **Hit Impact**: vết cắt chéo đúng góc vung trên mục tiêu, chớp sáng, mảnh vụn, vòng sóng. **Critical VFX**: khi chí mạng (rơi từ trên cao, không chạy...) có va chạm lớn hơn, tia sao, vòng sóng đôi, chữ 3D `CRIT <sát thương>` và âm thanh riêng. **Combo VFX**: đếm đòn liên tiếp, vết chém to dần, tự đổi kiểu theo vòng lặp, đòn thứ 4 ra Thần Phạt Kích, hiện chữ `COMBO ×N`.
- **Menu riêng** `/asw vfx`: mỗi người bật/tắt Slash Trail, Hit Impact, Critical, Combo, Elemental, chọn chất lượng Thấp/Trung bình/Cao/Cực cao, chọn kiểu chém (chuột phải = xem thử) và nguyên tố. Admin có thêm trang quản trị máy chủ (công tắc tổng, giới hạn, tự hạ chất lượng khi TPS thấp, bật/tắt từng kiểu). Cũng mở được từ `/asw admin`.
- **Cấu hình**: `vfx.yml` (màu, bộ khối, kiểu chém, giới hạn). Chỉnh trong GUI lưu ở `gui-overrides.yml` (mục `vfx.global`); cài đặt từng người lưu ở `vfx-players.yml`.
- **Hiệu năng**: mỗi vết chém bị giới hạn số Display theo chất lượng (`limits.max-displays-per-slash`), tối đa vài vết đồng thời mỗi người, bỏ qua khi tổng Display của máy chủ vượt ngưỡng (ưu tiên kỹ năng), tự hạ chất lượng khi TPS thấp. Mọi vật thể tự xoá khi hiệu ứng kết thúc.
- **Texture / mô hình tuỳ chỉnh**: trong `vfx.yml`, mục `elements.<nguyên tố>.item-model` (hoặc `styles.*` không hỗ trợ) điền khoá `item_model` của resource pack (ví dụ `astrax:slash/fire`) để thêm một tấm sprite ItemDisplay vào đường chém của nguyên tố đó. Để trống = chỉ dùng khối.

## Hiệu ứng kết liễu mới + menu riêng

- 6 kiểu mới (toàn bộ bằng Display Entity, không particle): `THIEN_LOI` (Thiên Lôi Phán Quyết), `HUYET_NGUYET` (Huyết Nguyệt Giáng Thế), `BACH_HO` (Bạch Hổ Vồ Mồi), `HU_KHONG` (Hư Không Nuốt Chửng), `LONG_HON` (Long Hồn Thăng Thiên), `BANG_PHONG` (Băng Phong Vĩnh Cửu). Tổng cộng 12 kiểu.
- **Menu riêng `/asw finisher`** (quyền `asw.finisher`): bật/tắt kết liễu của bản thân, chọn Tự động / Ngẫu nhiên / từng kiểu, Shift hoặc chuột phải để xem thử ngay trước mặt. Admin bấm nút ở góc phải dưới để sang chế độ quản trị (bật hệ thống, chỉ-người-chơi, đòn đánh thường, bán kính thông báo, kích thước, kiểu mặc định, kiểu nào được phép). Cũng có nút trong `/asw admin`.
- Cấu hình thêm trong `config.yml` mục `finisher`: `melee-kills`, `scale`, `styles-enabled`, `colors.<KIỂU>.glow/accent`.
- Lệnh thử cũ vẫn dùng được: `/asw finisher <kiểu> [kỹ năng]` (admin).

- Thêm 4 kiểu nữa (tổng 16): `KIEM_VU` (Vạn Kiếm Giáng Thế), `PHUONG_HOANG` (Phượng Hoàng Niết Bàn), `TINH_VAN` (Tinh Vân Sụp Đổ), `AM_DAO` (Ám Ảnh Đoạt Mệnh).

## Sách hiệu ứng & Sách Hủy Ép

- `/asw fxbook <người> <FINISHER|SLASH> <kiểu> [số lượng]`: sách ép **kiểu kết liễu** hoặc **đường chém** vào vũ khí. Cầm sách bằng chuột, bấm vào vũ khí trong túi đồ. Hiệu ứng trên vũ khí được ưu tiên hơn cài đặt cá nhân và menu; ép sách mới cùng loại sẽ thay và trả sách cũ.
- `/asw unbindbook <người> [số lượng]`: **Sách Hủy Ép**. Bấm vào vũ khí: vũ khí trở về trống, mọi sách kỹ năng và sách hiệu ứng đã ép được trả lại thành sách riêng đúng cấp như ban đầu.
- Cùng quyền `asw.givebook` để tặng và `asw.book.use` để dùng.

- Đường kiếm chỉ hiện khi **chém trúng người chơi** (`slash-trail.trigger: HIT_PLAYER` trong `vfx.yml`). Đổi `HIT_ENTITY` để trúng quái cũng hiện, hoặc `SWING` để hiện mỗi lần vung.

## Hiệu ứng cao cấp (phải dùng sách)

- Kỹ năng, hiệu ứng kết liễu và đường kiếm đều phải ép bằng sách vào vũ khí mới dùng được (`premium.slash-requires-book`, `premium.finisher-requires-book` trong `config.yml`, đặt `false` để mở lại cho mọi người).
- `/asw books` giờ có 3 tab: **Sách Kỹ Năng**, **Sách Kết Liễu**, **Sách Đường Kiếm**, cùng nút lấy **Sách Hủy Ép**. Bấm một sách để lấy.
- Menu `/asw finisher` và `/asw vfx` vẫn dùng để xem thử hiệu ứng.

## Sở hữu hiệu ứng (mở khóa bằng sách)

- Sách Đường Kiếm / Sách Kết Liễu giờ **chuột phải để mở khóa vĩnh viễn** kiểu đó cho tài khoản (không còn ép vào vũ khí). Hiệu ứng chỉ hoạt động với kiểu bạn đã sở hữu.
- Menu **`/asw fx`** (hoặc `/asw collection`): bộ sưu tập 2 tab (Đường kiếm, Kết liễu), kiểu đã mở khóa chọn được, kiểu chưa có hiện khóa; Shift hoặc chuột phải để xem thử. Có "Tự động" xoay vòng các kiểu đã có.
- Lấy sách: `/asw books` (tab) hoặc `/asw fxbook`. Admin tặng thẳng: `/asw fxunlock <người> <FINISHER|SLASH> <kiểu|ALL> [lock]`. Quyền `asw.fx.all` dùng mọi kiểu không cần mở khóa.
- Tắt cơ chế khóa: `premium.slash-requires-book` / `premium.finisher-requires-book` = `false` trong `config.yml`.

## Chất lượng hiệu ứng (menu cho thành viên)

- **`/asw quality`** (hoặc `/asw chatluong`, quyền `asw.vfx` mặc định cho mọi người): chọn chất lượng **Thấp / Trung bình / Cao / Cực cao**. Mức này giới hạn số Display tối đa của **mọi hiệu ứng** (kỹ năng, kết liễu, đường kiếm, va chạm) theo `effect-quality-factors` trong `vfx.yml`, và không vượt trần của máy chủ (`quality`); tự hạ 1 bậc khi TPS thấp.
- Hiệu ứng do boss tạo ra dùng chất lượng `boss-effect-quality` của máy chủ. Thành viên có thể **tắt hẳn hiệu ứng boss** hoặc **hiệu ứng của người chơi khác** chỉ trên màn hình của mình (không ảnh hưởng người khác).
- Menu còn bật/tắt đường kiếm, va chạm, chí mạng, chuỗi đòn, kết liễu và nối sang `/asw fx`, `/asw vfx`, `/asw finisher`.

## Lệnh admin / lệnh thành viên & xem thử hiệu ứng

- `/asw help` chỉ hiện **lệnh thành viên**; quản trị viên gõ `/asw help admin` để xem **lệnh quản trị**. Tab-complete cũng ẩn lệnh admin với người không có quyền.
- **Xem thử hiệu ứng kỹ năng** (mọi thành viên, quyền `asw.preview`): trong `/asw menu` bấm **Shift + chuột phải** vào kỹ năng (đã ép hoặc chưa ép) hoặc gõ `/asw preview <kỹ năng> [cấp]`. Không gây sát thương, không tốn hồi chiêu / thống kê, có thời gian chờ `preview.cooldown-seconds`.
- `/asw fx` và `/asw finisher`: Shift hoặc chuột phải vào hiệu ứng để xem thử, kể cả kiểu chưa mở khóa.

## 7 đường kiếm + 7 kết liễu cấp cao (anime RPG)

- **Đường kiếm:** `THIEN_KHUNG_NGUYET_TRAM` Thiên Khung Nguyệt Trảm, `PHUONG_HOANG_LIET_TRAM` Phượng Hoàng Liệt Trảm, `HU_KHONG_DOAN_GIOI` Hư Không Đoạn Giới, `LOI_LONG_THIEN_TRAM` Lôi Long Thiên Trảm, `BANG_TINH_PHA_NGUYET` Băng Tinh Phá Nguyệt, `HUYET_NHAT_THIEN_TRAM` Huyết Nhật Thiên Trảm, và **`ASTRA_NGUYEN_SO_TRAM` Astra Nguyên Sơ Trảm (MYTHIC / DIVINE)**. Bảng màu, bộ khối và âm thanh từng kiểu chỉnh trong `vfx.yml` mục `styles.*` (`sound:`).
- **Kết liễu:** `THAN_PHAN` Thần Phán Giáng Lâm, `VINH_HANG_BANG_TANG` Vĩnh Hằng Băng Táng, `HU_VO_THON_PHE` Hư Vô Thôn Phệ, `PHUONG_HOANG_TAI_SINH` Phượng Hoàng Tái Sinh, `LOI_DE_CHUNG_CUC` Lôi Đế Chung Cực, `NHAT_THUC_HUY_DIET` Nhật Thực Hủy Diệt, và **`ASTRA_PHAN_QUYET` ASTRA – Phán Quyết Khởi Nguyên (MYTHIC / DIVINE)**: nhân vật chính là biểu tượng ASTRA, vòng năng lượng hội tụ thành cột sáng, kích thước ×1.25, thông báo bán kính gấp đôi.
- Mỗi kết liễu có mở đầu, cao trào, kết thúc và **hai âm thanh riêng** (mở đầu, cao trào), đổi bằng `finisher.sounds.<KIỂU>.open/.climax` trong `config.yml`.
- Bật/tắt từng kiểu: `finisher.styles-enabled.<KIỂU>` và `styles.<kiểu>.enabled`. Giới hạn lag: `effects.max-displays-per-effect`, chất lượng `/asw quality`. Không dùng particle.
- Đều xuất hiện trong `/asw fx` (có nhãn MYTHIC), mở khóa bằng `/asw fxbook` / `/asw books`.
- Lưu ý: menu `/asw vfx` chỉ hiện 12 kiểu đầu; dùng `/asw fx` để chọn đủ.

## Menu gọn hơn

- **`/asw`** mở **Menu chính** (Kỹ năng · Bộ sưu tập hiệu ứng · Cài đặt hiệu ứng · Sổ tay boss · Hướng dẫn · Quản trị). Mọi menu con đều có nút **« Menu chính** để quay lại.
- Thành viên chỉ cần nhớ: `/asw`, `/asw menu`, `/asw fx`, `/asw quality`, `/asw preview`. `/asw vfx` (nguyên tố & màu chém) nằm trong Cài đặt hiệu ứng; `/asw finisher` mở thẳng tab Kết liễu của bộ sưu tập (admin: mở trang cấu hình kết liễu).
- `/asw help` nhóm lệnh admin theo mục: Chung · Kỹ năng · Sách & hiệu ứng · Boss.

- **Xem thử không cần Shift / chuột phải nữa:** trong `/asw menu` và `/asw fx` có nút **Xem thử** (bật/tắt); bật rồi bấm vào kỹ năng hoặc kiểu hiệu ứng bất kỳ để xem, ai cũng dùng được.

## Kỹ năng chỉ ép bằng sách; `/asw menu` chỉ để xem

- Thành viên: `/asw menu` **chỉ để xem** kỹ năng trên vũ khí, xem thử hiệu ứng (nút Xem thử). Ép / nâng cấp / tháo bằng menu chỉ dành cho admin.
- Muốn có kỹ năng: **kéo Sách Kỹ Năng thả lên vũ khí** trong túi đồ.
- **Chỉ cùng cấp mới lên cấp:** sách cấp N thả lên vũ khí đang có kỹ năng đó cấp N thì lên N+1. Sách cao hơn đưa kỹ năng lên đúng cấp sách; sách thấp hơn bị từ chối (`books.equal-level-upgrade`).
- **Gộp sách:** kéo một sách thả lên sách khác cùng kỹ năng và **cùng cấp** để ra 1 sách cấp +1 (`books.merge-enabled`).
- **Gộp vũ khí:** kéo vũ khí thả lên vũ khí khác; các kỹ năng chung **cùng cấp** trên vũ khí đích lên +1 cấp, vũ khí thả vào bị dùng hết (`weapons.merge-enabled`). Không có kỹ năng chung cùng cấp thì chỉ hoán đổi ô như thường.

## ECLIPSE GOD – Boss cuối (boss thứ 16)
`bosses.yml: eclipse_god` (FINAL, rồng, 5 pha 100/80/60/40/10%, tuyệt kỹ ETERNAL ECLIPSE, phần thưởng + danh hiệu GOD SLAYER). Cần hạ `ast_rax` trước.
10 skill riêng của boss (boss-only) nằm cuối `skills.yml`, dùng khóa `based-on: <skill gốc>` để mượn mã thực thi và có chỉ số/màu/khối riêng (có thể chỉnh).
HP đặt 60000 vì Minecraft không hỗ trợ 500.000.000; muốn cao hơn cứ tăng `health` (máu thật của thực thể bị giới hạn bởi `boss.hp-cap`, phần dư quy đổi thành giảm sát thương).

## Phần thưởng theo sát thương
Tỉ lệ rơi và số lượng vật phẩm/sách tăng theo % sát thương lên boss (`boss.reward-scaling` trong config.yml). Người đứng đầu có thêm hệ số `top-bonus`; dưới `rewards.min-damage-percent` của boss thì không nhận gì.

## Bảng xếp hạng sát thương
Sau khi hạ boss hiện top `boss.leaderboard.size` (mặc định 5) người gây sát thương nhiều nhất cho người chơi gần đó; ai ngoài top nhận thêm dòng hạng của riêng mình. Mẫu chữ ở `boss.rank-*` trong messages.yml.

## Triệu Hồi Đệ Tử (`trieu_hoi_de_tu`)
Gọi các đệ tử mô hình 3D (Display Entity, không phải mob) lao tới đánh mục tiêu bạn vừa đánh trong `target-memory` giây; nếu không có thì chọn kẻ gần nhất. Số đệ tử, sát thương, tốc độ, thời gian tồn tại chỉnh trong `skills.yml` (`count`, `damage`, `speed`, `attack-interval`, `duration`). Là skill thường: lấy qua sách như các skill khác.

## Mô hình Rồng Tây (boss hình rồng)
Các boss `shape: DRAGON` (Cổ Long Băng Giá, Hắc Long Đế Vương, Astra Dragon Long Thần, Hỗn Mang Long Đế, AST-RAX, ECLIPSE GOD) dùng mô hình Rồng Tây mới: thân vạm vỡ, cổ, đầu có sừng/răng/mắt sáng, đuôi uốn lượn có lưỡi, 4 chân đi theo nhịp bước, đôi cánh có xương, ngón và màng, phun lửa khi ra chiêu, vòng hào quang khi thức tỉnh. Số khối tối đa: `boss.dragon-parts` (config.yml, mặc định 110; giảm theo chất lượng đồ họa boss). Màu/khối lấy từ `model.blocks` và `glow-color` của từng boss. Boss hình người/cây/pha lê giữ nguyên.

## Nâng cấp mô hình boss khác
- Boss hình người (`HUMANOID`): chiến binh giáp trụ (mũ có sừng, mắt sáng, vai giáp, găng, giáp chân, áo choàng bay theo bước đi, lõi ngực phát sáng), đôi cánh lông vũ 2 lớp, 2 vòng hào quang ngược chiều, 3 thanh kiếm bay quanh. Khi `full-body: false` chỉ hiện cánh/hào quang/kiếm bay quanh thân thật. Giới hạn khối: `boss.humanoid-parts`.
- Boss hình cây: thân xoắn có khuôn mặt, rễ 2 đốt, cành + cành phụ, tán lá phát sáng, bào tử bay, dây leo rũ.
- Boss hình pha lê: viên ngọc 3 lớp, trụ pha lê mọc từ đất, 3 vòng ma pháp, mảnh bay, tia sáng và đĩa ma pháp. Giới hạn khối cây/pha lê: `boss.shape-parts`.
