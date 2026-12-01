# LunarZombieApocalyps

Plugin cho **Paper 26.3** (Java 25, Gradle) mô phỏng kịch bản tận thế zombie: truy đuổi người chơi trong phạm vi 64 block không cần tầm nhìn trực tiếp (non-LOS), đào xuyên tường theo luật riêng của từng biến thể zombie, đặt/phá block với Zombie Villager ở mọi độ cao, và phá nguồn sáng/phương tiện trong bán kính 3 block.

---

## 1. Phiên bản mục tiêu & Yêu cầu hệ thống

- **Server mục tiêu**: Paper `26.3` (xác minh với `paper-api:26.3.build.273-stable` và `paper-26.3-273.jar`)
- **API version (`plugin.yml`)**: `'26.3'`
- **Java Runtime**: Java 25 (xác minh biên dịch & chạy test với Amazon Corretto `25.0.5.1`)
- **Nền tảng hỗ trợ**: Paper `26.3` (chưa hỗ trợ Folia — xem mục Giới hạn bên dưới)

---

## 2. Ma trận luật hành vi theo biến thể Zombie

| Biến thể (`EntityType`) | Gồm dạng Baby? | Luật đào block thường | Đặt block (cầu / trụ) | Phá Utility & Vehicle (bán kính `3.0` block) |
| --- | --- | --- | --- | --- |
| `ZOMBIE`, `HUSK`, `DROWNED` | Có (kế thừa đúng luật biến thể gốc) | Mọi block tại **`Y <= 60`** (trừ chất lỏng, block bảo vệ, container bảo vệ); từ chối ở `Y >= 61` | Không | **Có, ở mọi độ cao Y** |
| `ZOMBIFIED_PIGLIN` | Có (kế thừa đúng luật biến thể gốc) | **Chỉ đào `NETHERRACK`** (không mở rộng sang các block khác) | Không | **Có, ở mọi độ cao Y** |
| `ZOMBIE_VILLAGER` | Có (kế thừa đúng luật biến thể gốc) | **Phá block ở MỌI độ cao Y** (trừ chất lỏng, block bảo vệ, container bảo vệ) | **Có, ở MỌI độ cao Y** (tách biệt với zombie thường) | **Có, ở mọi độ cao Y** |

### Truy đuổi không cần tầm nhìn (Non-LOS Pursuit)

- Phạm vi mặc định: **`64.0` block** (`pursuit.range`).
- Zombie tự nâng `Attribute.FOLLOW_RANGE` lên ít nhất `pursuit.range`, tìm người chơi hợp lệ gần nhất trong thế giới mà **không cần tầm nhìn trực tiếp**, kích hoạt `EntityTargetLivingEntityEvent` (tôn trọng hủy từ plugin khác), điều hướng bằng Paper `Pathfinder`, và đào các block cản phía trước / trên trần / dưới sàn để tiếp cận.

### Ngoại lệ Utility Blocks & Vehicles (mọi độ cao Y, bán kính `3.0` block)

Tất cả 5 biến thể zombie (cả adult và baby) đều có thể phá các đối tượng sau ở **mọi độ cao Y** trong bán kính `3.0` block (trừ khi thuộc danh sách bảo vệ):

- **Torches**: `TORCH`, `WALL_TORCH`, `SOUL_TORCH`, `SOUL_WALL_TORCH`, `REDSTONE_TORCH`, `REDSTONE_WALL_TORCH`, `COPPER_TORCH`, `COPPER_WALL_TORCH`
- **Lanterns**: `LANTERN`, `SOUL_LANTERN`, `SEA_LANTERN`, `COPPER_LANTERN`, `EXPOSED_COPPER_LANTERN`, `WEATHERED_COPPER_LANTERN`, `OXIDIZED_COPPER_LANTERN`, `WAXED_COPPER_LANTERN`, `WAXED_EXPOSED_COPPER_LANTERN`, `WAXED_WEATHERED_COPPER_LANTERN`, `WAXED_OXIDIZED_COPPER_LANTERN`
- **Campfires**: `CAMPFIRE`, `SOUL_CAMPFIRE`
- **Jack-o'-Lantern**: `JACK_O_LANTERN`
- **Vehicles**: `Boat` và `Minecart` (trừ `CommandMinecart` luôn được bảo vệ, và các phương tiện chứa kho đồ khi `safety.protect-inventory-vehicles: true`)

---

## 3. Danh sách bảo vệ & Chống lách luật an toàn

### Tập block bảo vệ cốt lõi (`CORE_PROTECTED_BLOCKS`)

Khi `safety.enforce-core-protected-blocks: true` (mặc định), các block sau **luôn bị từ chối phá và đặt** ở mọi độ cao, kể cả khi bị xóa khỏi `safety.protected-blocks` trong `config.yml`:

1. `BEDROCK`
2. `BARRIER`
3. `COMMAND_BLOCK`
4. `CHAIN_COMMAND_BLOCK` (biến thể command block)
5. `REPEATING_COMMAND_BLOCK` (biến thể command block)
6. `STRUCTURE_BLOCK`
7. `STRUCTURE_VOID` (biến thể structure block)
8. `JIGSAW`
9. `NETHER_PORTAL`
10. `END_PORTAL`
11. `END_PORTAL_FRAME` (khung cổng End)
12. `END_GATEWAY` (cổng End Gateway)

### Bảo vệ chất lỏng & kho đồ (Inventory Safety)

- **Chất lỏng**: `WATER`, `LAVA`, `BUBBLE_COLUMN` và mọi block có `block.isLiquid() == true` **không bao giờ bị phá hoặc ghi đè khi đặt block**.
- **Block ngập nước (`Waterlogged`)**: Khi `safety.preserve-waterlogged-fluid: true` (mặc định), phá một block đang waterlogged sẽ đặt lại `WATER` để không làm mất nguồn nước.
- **Command Minecart**: `CommandMinecart` luôn bị từ chối phá như một biến thể của command block.
- **Container & Phương tiện chứa đồ**:
  - Mặc định `safety.protect-inventory-containers: true` chặn phá mọi `Container` / `InventoryHolder` (Chest, Barrel, Shulker Box, Furnace, Hopper, Dispenser, Dropper, Jukebox, Chiseled Bookshelf, Lectern, v.v.).
  - Mặc định `safety.protect-inventory-vehicles: true` chặn phá `ChestBoat`, `StorageMinecart`, `HopperMinecart` (và mọi vehicle implement `InventoryHolder`).
  - Ngay cả khi quản trị viên chủ động tắt cờ bảo vệ kho đồ hoặc tắt `drop-broken-blocks`, plugin vẫn rơi đầy đủ vật phẩm trong inventory trước khi xóa block/vehicle — **không bao giờ xóa ngầm vật phẩm**.

---

## 4. Các giả định thiết kế & Giới hạn tương thích

1. **Phạm vi bán kính `3.0` block**: Áp dụng cho mọi tương tác phá block, đặt block, phá utility block và phá boat/minecart (tính từ vị trí zombie tới tâm block hoặc vị trí vehicle).
2. **Ngoại lệ Utility & Vehicle ở mọi độ cao Y**: Ưu tiên đánh giá sau lớp bảo vệ block/chất lỏng/container, nhưng trước giới hạn `Y <= 60` của zombie thường và trước giới hạn chỉ-netherrack của Zombified Piglin.
3. **Mặc định nhắm mục tiêu người chơi**: Mặc định `pursuit.target-game-modes` chỉ gồm `SURVIVAL` và `ADVENTURE` (không nhắm `CREATIVE` hoặc `SPECTATOR` trừ khi quản trị viên cấu hình thêm). Người chơi có quyền `lunarzombieapocalyps.bypass` được miễn trừ truy đuổi non-LOS.
4. **Không ép tải chunk (No Forced Chunk Loads)**: Mọi thao tác quét, đào, đặt block đều kiểm tra `World#isChunkLoaded(x >> 4, z >> 4)` trước khi truy cập block.
5. **Tương thích plugin bảo vệ (Protection Plugins)**:
   - Plugin phát các event có thể hủy (cancellable) trước mọi tác động thế giới: `EntityTargetLivingEntityEvent`, `EntityChangeBlockEvent` (cho cả đào và đặt), `VehicleDamageEvent`, `VehicleDestroyEvent`, đồng thời tôn trọng `GameRules.MOB_GRIEFING` (`respect-mob-griefing-gamerule: true`).
   - **Giới hạn**: Các plugin bảo vệ chỉ lắng nghe `BlockBreakEvent` / `BlockPlaceEvent` (dành cho `Player`) mà **không** lắng nghe `EntityChangeBlockEvent` hoặc `VehicleDestroyEvent` sẽ không tự chặn hành vi của mob trừ khi cấu hình thêm cờ chặn mob griefing/entity change block.
6. **Không hỗ trợ Folia**: Bộ điều khiển hiện dùng `BukkitScheduler` chuẩn trên main thread của Paper; không dùng trực tiếp trên Folia.

---

## 5. Cấu hình (`config.yml`), Cooldown & Giới hạn tải

Tệp mặc định nằm tại `src/main/resources/config.yml` và được tự sinh vào `plugins/LunarZombieApocalyps/config.yml`.

| Khóa cấu hình | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `enabled` | `true` | Bật/tắt toàn bộ hành vi plugin |
| `allowed-worlds` | `[]` | Để trống = mọi world; liệt kê tên world để giới hạn |
| `respect-mob-griefing-gamerule` | `true` | Tôn trọng `GameRules.MOB_GRIEFING` của từng world |
| `pursuit.range` | `64.0` | Tầm truy đuổi không cần LOS (block) |
| `pursuit.target-game-modes` | `[SURVIVAL, ADVENTURE]` | Chế độ chơi bị truy đuổi |
| `pursuit.move-speed` | `1.05` | Tốc độ điều hướng `Pathfinder#moveTo` |
| `interaction.radius` | `3.0` | Bán kính phá/đặt block và phá vehicle |
| `interaction.standard-dig-max-y` | `60` | Ngưỡng Y tối đa cho Zombie/Husk/Drowned (+ baby) |
| `interaction.progressive-digging` | `true` | Đào nhiều nhịp theo độ cứng block + gửi hiệu ứng nứt (`sendBlockDamage`) |
| `interaction.min-dig-steps` / `max-dig-steps` | `1` / `12` | Số nhịp đào tối thiểu/tối đa cho mỗi block |
| `interaction.drop-broken-blocks` | `true` | Rơi vật phẩm khi phá block/vehicle |
| `interaction.villager-place-material` | `COBBLESTONE` | Vật liệu Zombie Villager đặt (tự fallback về `COBBLESTONE` nếu không hợp lệ/bị bảo vệ) |
| `interaction.villager-allow-bridging` / `villager-allow-pillaring` | `true` / `true` | Cho phép Zombie Villager bắc cầu / xếp trụ lên cao |
| `cooldowns.dig-ticks` | `20` | Thời gian chờ giữa các nhịp đào (tick) |
| `cooldowns.place-ticks` | `25` | Thời gian chờ giữa các lần đặt block của Zombie Villager |
| `cooldowns.utility-break-ticks` | `15` | Thời gian chờ phá utility block |
| `cooldowns.vehicle-break-ticks` | `20` | Thời gian chờ phá boat/minecart |
| `scheduler.tick-interval` | `5` | Chu kỳ chạy scheduler (tick) |
| `scheduler.max-zombies-per-cycle` | `40` | Số zombie tối đa xử lý mỗi chu kỳ (round-robin) |
| `scheduler.max-block-ops-per-cycle` | `16` | Số thao tác block tối đa mỗi chu kỳ |
| `scheduler.max-vehicle-breaks-per-cycle` | `8` | Số thao tác phá vehicle tối đa mỗi chu kỳ |
| `scheduler.stale-state-ticks` | `600` | Thời gian tự dọn trạng thái zombie không còn hoạt động |
| `safety.enforce-core-protected-blocks` | `true` | Luôn ép bảo vệ 12 block cốt lõi |
| `safety.protect-inventory-containers` | `true` | Bảo vệ block có `Container`/`InventoryHolder` |
| `safety.protect-inventory-vehicles` | `true` | Bảo vệ boat/minecart có `InventoryHolder` |
| `safety.preserve-waterlogged-fluid` | `true` | Giữ lại nước khi phá block waterlogged |
| `safety.protected-blocks` | 12 block cốt lõi | Danh sách vật liệu bảo vệ bổ sung |

---

## 6. Lệnh & Quyền

| Lệnh | Alias | Quyền | Mặc định | Mô tả |
| --- | --- | --- | --- | --- |
| `/lunarzombie reload` | `/lza reload` | `lunarzombieapocalyps.admin` | `op` | Nạp lại `config.yml`, dọn crack overlay cũ và khởi động lại scheduler an toàn |
| `/lunarzombie status` | `/lza status` | `lunarzombieapocalyps.admin` | `op` | Xem trạng thái cấu hình đang chạy và số zombie đang theo dõi |
| *(Quyền bị động)* | — | `lunarzombieapocalyps.bypass` | `false` | Miễn trừ người chơi khỏi truy đuổi non-LOS của plugin |

---

## 7. Hướng dẫn Build & Cài đặt

### Build từ mã nguồn (Gradle + Java 25)

```bash
./gradlew clean build
```

Tệp JAR đầu ra nằm tại:

```text
build/libs/LunarZombieApocalyps-1.0.0.jar
```

### Cài đặt trên máy chủ Paper 26.3

1. Đảm bảo máy chủ chạy **Paper 26.3** với **Java 25**.
2. Sao chép `build/libs/LunarZombieApocalyps-1.0.0.jar` vào thư mục `plugins/` của máy chủ.
3. Khởi động máy chủ để sinh `plugins/LunarZombieApocalyps/config.yml`, tùy chỉnh nếu cần, rồi chạy `/lunarzombie reload`.

### Thử nghiệm cục bộ (`test-server/`)

Một máy chủ thử nghiệm cục bộ dùng `paper-26.3-273.jar` đã được chuẩn bị sẵn trong `test-server/` (được `.gitignore` bỏ qua) với `eula=false`. Để chạy live gameplay trên máy cá nhân:

1. Đọc và tự xác nhận đồng ý với Minecraft EULA (`https://aka.ms/MinecraftEULA`) trong `test-server/eula.txt` (`eula=true`).
2. Khởi chạy từ thư mục `test-server/`:
   ```bash
   java -Xms512M -Xmx1G -jar paper-26.3-273.jar --nogui
   ```

---

## 8. Trạng thái kiểm chứng (Phân tách rõ Unit/Build vs Live Gameplay)

- **Đã kiểm chứng trực tiếp bằng công cụ**:
  - Version Gate `paper 26.3` trên API/Maven chính thức của PaperMC.
  - Biên dịch sạch với Java 25 (`-Xlint:all -Xlint:-processing`, 0 cảnh báo) và đóng gói `LunarZombieApocalyps-1.0.0.jar`.
  - **23/23 unit tests JUnit 5 PASSED** bao phủ ranh giới `Y=60`/`Y=61`, bán kính `3.0`/`3.01`, block bảo vệ & chất lỏng, Zombified Piglin chỉ netherrack, baby inheritance, Zombie Villager mọi độ cao, truy đuổi non-LOS `64.0`/`64.01`, bảo vệ container/inventory vehicle/`CommandMinecart`, tải `config.yml`, và cooldown/tiến độ đào.
  - Bootstrap pre-EULA trên `Paper 26.3-273` (`eula=false`): `PluginInitializerManager` nhận diện và khởi tạo thành công `LunarZombieApocalyps (1.0.0)` trước khi server dừng đúng quy định EULA.
- **Chưa kiểm chứng live**:
  - Chưa chạy `onEnable()`, chưa vào thế giới với client Minecraft `26.3` để kiểm chứng thực tế hành vi pathfinding, đào xuyên tường, đặt block cầu/trụ, và tương tác trực tiếp với plugin bảo vệ bên thứ ba (vì không tự động chấp nhận Minecraft EULA thay người dùng).
