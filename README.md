# LunarZombieApocalyps

Plugin tận thế zombie cho máy chủ Paper. Zombie có thể phát hiện người chơi sau tường, đào đường truy đuổi và phá nguồn sáng. Zombie dân làng còn có thể đặt block để bắc cầu hoặc leo lên cao.

> Plugin có thể phá công trình và thay đổi thế giới. Hãy sao lưu world và thử trên server phụ trước khi sử dụng.

## Phiên bản

- Dải phiên bản mục tiêu: **Paper 1.21.11–26.3**.
- Java: **21** cho Paper 1.21.11; **25** cho Paper 26.1 trở lên.
- Không hỗ trợ Folia.

Bản hiện tại đã kiểm tra khởi động và lệnh quản trị trên Paper 1.21.11. Gameplay và khả năng tương thích trên toàn bộ dải phiên bản chưa được kiểm chứng đầy đủ.

## Tính năng

- Phát hiện và truy đuổi người chơi trong phạm vi **64 block**, không cần nhìn thấy trực tiếp.
- Phá và đặt block trong phạm vi **3 block** tính từ zombie.
- Mặc định chỉ nhắm người chơi ở chế độ **Survival** và **Adventure**.
- Áp dụng cho cả dạng trưởng thành và dạng con của các loại zombie bên dưới.

| Loại zombie | Khả năng đào | Khả năng đặt block |
| --- | --- | --- |
| Zombie, Husk, Drowned | Đào block tại Y ≤ 60, trừ các block được bảo vệ | Không |
| Zombified Piglin | Đào netherrack ở mọi độ cao | Không |
| Zombie dân làng | Đào block ở mọi độ cao, trừ các block được bảo vệ | Đặt cobblestone để bắc cầu và xếp trụ |

Tất cả các loại trên có thể phá đuốc, đèn lồng, đèn biển, lửa trại, đèn bí ngô cùng các biến thể nguồn sáng được hỗ trợ, thuyền và minecart trong phạm vi 3 block ở mọi độ cao. Phương tiện chứa đồ được bảo vệ theo mặc định.

## Cài đặt

1. Chuẩn bị file `LunarZombieApocalyps-1.0.0.jar` và sao lưu world.
2. Tắt server, chép file JAR vào thư mục `plugins/`.
3. Khởi động server để tạo file `plugins/LunarZombieApocalyps/config.yml`.
4. Chỉnh cấu hình theo nhu cầu rồi chạy `/lza reload`.

Khi thay file JAR hoặc cập nhật plugin, hãy tắt và khởi động lại server.

## Lệnh và quyền

| Lệnh | Chức năng | Quyền |
| --- | --- | --- |
| `/lza status` | Xem trạng thái plugin | `lunarzombieapocalyps.admin` |
| `/lza reload` | Nạp lại cấu hình | `lunarzombieapocalyps.admin` |

Có thể dùng `/lunarzombie` thay cho `/lza`. Quyền quản trị được cấp mặc định cho OP.

Cấp quyền `lunarzombieapocalyps.bypass` để miễn trừ người chơi khỏi cơ chế truy đuổi của plugin. Quyền này không được cấp mặc định, kể cả cho OP.

## Cấu hình

Chỉnh các mục sau trong `plugins/LunarZombieApocalyps/config.yml`, sau đó chạy `/lza reload`:

| Mục | Mặc định | Công dụng |
| --- | --- | --- |
| `enabled` | `true` | Bật hoặc tắt plugin |
| `allowed-worlds` | `[]` | World áp dụng; để trống là tất cả world |
| `pursuit.range` | `64.0` | Phạm vi phát hiện và truy đuổi |
| `interaction.radius` | `3.0` | Phạm vi phá và đặt block, phá phương tiện |
| `interaction.standard-dig-max-y` | `60` | Giới hạn độ cao đào của Zombie, Husk và Drowned |
| `interaction.villager-place-material` | `COBBLESTONE` | Block zombie dân làng dùng để xây |
| `safety.protect-inventory-containers` | `true` | Bảo vệ rương và các block chứa đồ |
| `safety.protect-inventory-vehicles` | `true` | Bảo vệ thuyền và minecart chứa đồ |
| `safety.protected-blocks` | Danh sách có sẵn | Thêm các block không muốn zombie phá hoặc ghi đè |

File cấu hình có thêm tùy chọn tốc độ truy đuổi, thời gian giữa các lần phá/đặt block và bật/tắt khả năng bắc cầu, xếp trụ.

## Bảo vệ và lưu ý

- Zombie không phá hoặc ghi đè nước, lava. Khi phá block ngập nước, mặc định nước được giữ lại.
- Mặc định bảo vệ bedrock, barrier, các loại command block, structure block, structure void, jigsaw, block cổng Nether/End, khung cổng End và End gateway.
- Minecart command block luôn được bảo vệ.
- Plugin mặc định tôn trọng gamerule `mobGriefing`. Nếu zombie không phá hoặc đặt block, hãy kiểm tra gamerule và cấu hình plugin.
- Plugin bảo vệ vùng có thể cần bật cờ chống mob phá hoại. Hãy thử tại vùng được bảo vệ trước khi mở server cho người chơi.

## Báo lỗi

Tạo [issue](https://github.com/KurosawaTomoya/LunarZombieApocalyps/issues) kèm phiên bản Paper, phiên bản Java, cách tái hiện và log lỗi nếu có. Không gửi mật khẩu, token hoặc thông tin riêng tư trong log.
