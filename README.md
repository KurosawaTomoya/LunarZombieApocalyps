# LunarZombieApocalyps

**Tiếng Việt** | [English](README.en.md)

Plugin tận thế zombie cho máy chủ Paper. Zombie có thể phát hiện người chơi sau tường, đào đường truy đuổi, phá nguồn sáng và đặt block để bắc cầu hoặc xếp trụ leo lên cao.

**[Tải xuống trên Modrinth](https://modrinth.com/plugin/lunarzombieapocalyps)**

> Plugin có thể phá công trình và thay đổi thế giới. Hãy sao lưu world và thử trên server phụ trước khi sử dụng.

## Phiên bản

- Dải phiên bản mục tiêu: **Paper 1.21.11–26.3**.
- Java: **21** cho Paper 1.21.11; **25** cho Paper 26.1 trở lên.
- Không hỗ trợ Folia.

## Tính năng

- Phát hiện và truy đuổi người chơi theo phạm vi **ngang 64 block** và **dọc ±64 block** (mặc định), không cần nhìn thấy trực tiếp.
- Phá và đặt block trong phạm vi **3 block** tính từ zombie.
- Mặc định chỉ nhắm người chơi ở chế độ **Survival** và **Adventure**.
- Áp dụng cho cả dạng trưởng thành và dạng con của các loại zombie bên dưới.

| Loại zombie | Khả năng đào | Khả năng đặt block |
| --- | --- | --- |
| Zombie, Husk, Drowned | Đào block tại Y ≤ 60, trừ các block được bảo vệ | Đặt `COBBLESTONE` (mặc định) tại Y ≤ 60 để bắc cầu và xếp trụ |
| Zombified Piglin | Chỉ đào `NETHERRACK` ở mọi độ cao | Chỉ đặt `NETHERRACK` tại Y ≤ 60 để bắc cầu và xếp trụ (bỏ qua vật liệu cấu hình chung) |
| Zombie dân làng | Đào block ở mọi độ cao, trừ các block được bảo vệ | Đặt `COBBLESTONE` (mặc định) ở mọi độ cao để bắc cầu và xếp trụ |

Zombie, Husk, Drowned và Zombie dân làng có thể phá đuốc, đèn lồng, đèn biển, lửa trại, đèn bí ngô cùng các biến thể nguồn sáng được hỗ trợ trong phạm vi 3 block ở mọi độ cao (Zombified Piglin chỉ phá `NETHERRACK`). Tất cả các loại trên đều có thể phá thuyền và minecart trong phạm vi 3 block ở mọi độ cao; phương tiện chứa đồ được bảo vệ theo mặc định.

## Cài đặt

1. Tải file JAR từ [Modrinth](https://modrinth.com/plugin/lunarzombieapocalyps) và sao lưu world.
2. Tắt server, chép file JAR vào thư mục `plugins/`.
3. Khởi động server để tạo hoặc tự động cập nhật `plugins/LunarZombieApocalyps/config.yml`.
4. Chỉnh cấu hình theo nhu cầu rồi chạy `/lza reload`.

Khi thay file JAR hoặc cập nhật plugin, hãy tắt và khởi động lại server. Nếu nâng cấp từ bản cũ, plugin tự động sao lưu `config.yml` thành `config-backup-*.yml` trước khi bổ sung các khóa còn thiếu và giữ nguyên thiết lập bạn đã chỉnh.

## Lệnh và quyền

| Lệnh | Chức năng | Quyền |
| --- | --- | --- |
| `/lza status` | Xem trạng thái plugin (gồm phạm vi truy đuổi ngang/dọc, bán kính tương tác, giới hạn đào, bảo vệ và số zombie đang theo dõi) | `lunarzombieapocalyps.admin` |
| `/lza reload` | Nạp lại cấu hình | `lunarzombieapocalyps.admin` |

Có thể dùng `/lunarzombie` thay cho `/lza`. Quyền quản trị được cấp mặc định cho OP.

Cấp quyền `lunarzombieapocalyps.bypass` để miễn trừ người chơi khỏi cơ chế truy đuổi của plugin. Quyền này không được cấp mặc định, kể cả cho OP.

## Cấu hình

Chỉnh các mục sau trong `plugins/LunarZombieApocalyps/config.yml`, sau đó chạy `/lza reload`:

| Mục | Mặc định | Công dụng |
| --- | --- | --- |
| `enabled` | `true` | Bật hoặc tắt plugin |
| `allowed-worlds` | `[]` | World áp dụng; để trống là tất cả world |
| `pursuit.horizontal-range` | `64.0` | Bán kính truy đuổi ngang X/Z (4–256 block) |
| `pursuit.vertical-range` | `64.0` | Chênh lệch độ cao tối đa trên/dưới khi truy đuổi (0–256 block) |
| `interaction.radius` | `3.0` | Phạm vi phá, đặt block và phá phương tiện |
| `interaction.standard-dig-max-y` | `60` | Giới hạn độ cao đào (tính cả mức này) của Zombie, Husk và Drowned |
| `interaction.standard-place-enabled` | `true` | Bật/tắt đặt block cho các biến thể không phải zombie dân làng |
| `interaction.standard-place-max-y` | `60` | Độ cao Y tối đa (tính cả mức này) của block được đặt bởi các biến thể không phải zombie dân làng |
| `interaction.standard-place-material` | `COBBLESTONE` | Block đặt của Zombie, Husk, Drowned (Zombified Piglin luôn đặt `NETHERRACK`) |
| `interaction.standard-allow-bridging` | `true` | Cho phép bắc cầu với các biến thể không phải zombie dân làng |
| `interaction.standard-allow-pillaring` | `true` | Cho phép xếp trụ với các biến thể không phải zombie dân làng |
| `interaction.villager-place-material` | `COBBLESTONE` | Block zombie dân làng dùng để xây ở mọi độ cao |
| `interaction.villager-allow-bridging` | `true` | Cho phép zombie dân làng bắc cầu |
| `interaction.villager-allow-pillaring` | `true` | Cho phép zombie dân làng xếp trụ |
| `safety.protect-inventory-containers` | `true` | Bảo vệ rương và các block chứa đồ |
| `safety.protect-inventory-vehicles` | `true` | Bảo vệ thuyền và minecart chứa đồ |
| `safety.protected-blocks` | Danh sách có sẵn | Thêm các block không muốn zombie phá hoặc ghi đè |

Khóa cũ `pursuit.range` vẫn được hỗ trợ làm giá trị dự phòng nếu thiếu `pursuit.horizontal-range` hoặc `pursuit.vertical-range`, và sẽ được tự động chuyển đổi sang hai khóa mới khi khởi động server.

File cấu hình có thêm tùy chọn tốc độ truy đuổi, đào từng bước theo độ cứng block, thời gian hồi chiêu (`cooldowns.*`) và giới hạn xử lý mỗi chu kỳ (`scheduler.*`).

## Bảo vệ và lưu ý

- Zombie không phá hoặc ghi đè nước, lava. Khi phá block ngập nước, mặc định nước được giữ lại.
- Mặc định bảo vệ bedrock, barrier, các loại command block, structure block, structure void, jigsaw, block cổng Nether/End, khung cổng End và End gateway.
- Minecart command block luôn được bảo vệ.
- Plugin mặc định tôn trọng gamerule `mobGriefing`. Nếu zombie không phá hoặc đặt block, hãy kiểm tra gamerule và cấu hình plugin.
- Plugin bảo vệ vùng có thể cần bật cờ chống mob phá hoại. Hãy thử tại vùng được bảo vệ trước khi mở server cho người chơi.

## Báo lỗi

Tạo [issue](https://github.com/KurosawaTomoya/LunarZombieApocalyps/issues) kèm phiên bản Paper, phiên bản Java, cách tái hiện và log lỗi nếu có. Không gửi mật khẩu, token hoặc thông tin riêng tư trong log.
