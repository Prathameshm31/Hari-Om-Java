package com.hariom.enterprise.config;

import com.hariom.enterprise.dto.CreateOrderRequest;
import com.hariom.enterprise.dto.OrderItemRequest;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.RetailerOrderService;
import com.hariom.enterprise.service.RetailerTrackingService;
import com.hariom.enterprise.service.RewardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Autowired
    private TierMasterRepository tierMasterRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private RetailerOrderService retailerOrderService;

    @Autowired
    private RetailerTrackingService retailerTrackingService;

    @Autowired
    private RewardService rewardService;

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seedTiers();
        seedCategoriesAndBrands();
        seedProducts();
        seedRetailers();
        seedOrders();
        seedRewards();
    }

    private void seedRewards() {
        if (rewardRepository.count() > 0) return;
        LocalDate today = LocalDate.now();
        rewardRepository.saveAll(List.of(
                reward("Branded T-Shirt", "Hari Om branded premium cotton t-shirt for loyal retailers.", 1000,
                        "Gift", today.minusMonths(6), today.plusMonths(6),
                        "Washable, unisex. One size fits most. Delivered within 10 days."),
                reward("₹500 Gift Voucher", "Redeem a ₹500 gift voucher from partnered retail outlets.", 500,
                        "Voucher", today.minusMonths(3), today.plusMonths(3),
                        "Valid for 90 days from date of issue. Non-transferable."),
                reward("Steel Water Bottle", "Insulated steel bottle to keep water cool through the day.", 800,
                        "Merchandise", today.minusMonths(2), today.plusMonths(6),
                        "750 ml capacity. Hand-wash recommended."),
                reward("Power Bank 10000mAh", "Fast-charge power bank for on-the-go retailers.", 1500,
                        "Electronics", today.minusMonths(1), today.plusMonths(9),
                        "Dual USB output, 10,000 mAh capacity. 1 year warranty."),
                reward("Diwali Gift Hamper", "Premium hamper with dry fruits, sweets and festive decor.", 2000,
                        "Festive", today.minusMonths(1), today.plusMonths(2),
                        "Ships before Diwali. Contents may vary by availability."),
                reward("Business Trip Voucher", "₹5,000 travel voucher for retail business trips.", 5000,
                        "Voucher", today, today.plusMonths(12),
                        "Claim via support desk. Travel within Maharashtra only.")
        ));
        log.info("Seeded rewards.");
    }

    private com.hariom.enterprise.entity.Reward reward(String name, String description, int points,
                                                       String category, LocalDate start, LocalDate end,
                                                       String terms) {
        return com.hariom.enterprise.entity.Reward.builder()
                .rewardName(name)
                .description(description)
                .requiredPoints(points)
                .rewardValue(new BigDecimal(points * 2))
                .category(category)
                .terms(terms)
                .startDate(start)
                .endDate(end)
                .status(com.hariom.enterprise.entity.RewardStatus.ACTIVE)
                .isDeleted(false)
                .createdBy("SYSTEM")
                .build();
    }

    private void seedTiers() {
        if (tierMasterRepository.count() > 0) return;
        tierMasterRepository.saveAll(List.of(
                tier("BRONZE", "0", 3, 0, 1, "New retailers. 3 points per ₹1,000 spent."),
                tier("SILVER", "500000", 4, 500, 2, "Total purchase above ₹5,00,000. 4 points per ₹1,000."),
                tier("GOLD", "1500000", 5, 1000, 3, "Total purchase above ₹15,00,000. 5 points per ₹1,000."),
                tier("PLATINUM", "5000000", 6, 2000, 4, "Total purchase above ₹50,00,000. 6 points per ₹1,000."),
                tier("DIAMOND", "10000000", 8, 4000, 5, "Total purchase above ₹1,00,00,000. 8 points per ₹1,000.")
        ));
        log.info("Seeded tier master.");
    }

    private TierMaster tier(String name, String min, int rate, int bonus, int order, String desc) {
        return TierMaster.builder()
                .tierName(Tier.valueOf(name))
                .minPurchaseValue(new BigDecimal(min))
                .rewardRate(rate)
                .bonusPoints(bonus)
                .displayOrder(order)
                .description(desc)
                .build();
    }

    private void seedCategoriesAndBrands() {
        boolean cats = categoryRepository.count() == 0;
        boolean brands = brandRepository.count() == 0;
        if (cats) {
            List<Category> categories = new ArrayList<>();
            for (String name : List.of("Cement", "Steel", "Bricks", "Sand", "Aggregate", "Pipes", "Paint", "Tiles", "Electrical", "Plumbing")) {
                categories.add(Category.builder().name(name).build());
            }
            categoryRepository.saveAll(categories);
        }
        if (brands) {
            List<Brand> brandList = new ArrayList<>();
            for (String name : List.of("UltraTech", "ACC", "Ambuja", "JSW", "Tata Tiscon", "Birla", "Asian Paints", "Nippon", "Astral", "Jaquar", "Legrand", "Finolex")) {
                brandList.add(Brand.builder().name(name).build());
            }
            brandRepository.saveAll(brandList);
        }
        if (cats || brands) log.info("Seeded categories and brands.");
    }

    private void seedProducts() {
        if (productRepository.count() > 0) return;
        Category cement = cat("Cement");
        Category steel = cat("Steel");
        Category bricks = cat("Bricks");
        Category sand = cat("Sand");
        Category agg = cat("Aggregate");
        Category pipes = cat("Pipes");
        Category paint = cat("Paint");
        Category tiles = cat("Tiles");
        Category electrical = cat("Electrical");
        Category plumbing = cat("Plumbing");

        Brand ultra = br("UltraTech");
        Brand acc = br("ACC");
        Brand ambuja = br("Ambuja");
        Brand jsw = br("JSW");
        Brand tata = br("Tata Tiscon");
        Brand birla = br("Birla");
        Brand asian = br("Asian Paints");
        Brand nippon = br("Nippon");
        Brand astral = br("Astral");
        Brand jaquar = br("Jaquar");
        Brand legrand = br("Legrand");
        Brand finolex = br("Finolex");

        List<Product> products = List.of(
                p("UltraTech OPC 53 Grade Cement", 420, "Bag", cement, ultra),
                p("ACC Gold Cement", 395, "Bag", cement, acc),
                p("Ambuja Cement", 385, "Bag", cement, ambuja),
                p("JSW TMT Bar 12mm", 68500, "Ton", steel, jsw),
                p("Tata Tiscon TMT Bar 16mm", 71000, "Ton", steel, tata),
                p("SAIL TMT Bar 10mm", 66500, "Ton", steel, birla),
                p("Red Clay Bricks", 12, "Piece", bricks, birla),
                p("Fly Ash Bricks", 9, "Piece", bricks, birla),
                p("River Sand", 1600, "Ton", sand, ambuja),
                p("M-Sand", 1450, "Ton", sand, acc),
                p("20mm Aggregate", 1350, "Ton", agg, ambuja),
                p("40mm Aggregate", 1250, "Ton", agg, acc),
                p("UPVC Pipe 2 inch", 850, "Piece", pipes, astral),
                p("PVC Pipe 4 inch", 1450, "Piece", pipes, finolex),
                p("Asian Paints Apex 20L", 6200, "Bucket", paint, asian),
                p("Nippon Paint 10L", 3100, "Bucket", paint, nippon),
                p("Vitrified Floor Tiles 60x60", 65, "Piece", tiles, birla),
                p("Ceramic Wall Tiles 30x45", 45, "Piece", tiles, asian),
                p("MCB Switch Board 6-Way", 480, "Piece", electrical, legrand),
                p("Copper Wire 2.5sqmm (90m)", 4200, "Coil", electrical, finolex),
                p("CPVC Pipe 1 inch", 320, "Piece", plumbing, astral),
                p("Water Tap Brass", 380, "Piece", plumbing, jaquar)
        );
        productRepository.saveAll(products);
        log.info("Seeded products.");
    }

    private Product p(String name, int price, String unit, Category category, Brand brand) {
        return Product.builder()
                .productName(name)
                .price(new BigDecimal(price))
                .quantity(500)
                .unit(unit)
                .category(category)
                .brand(brand)
                .gst(new BigDecimal("18"))
                .status(ProductStatus.ACTIVE)
                .isDeleted(false)
                .description(name + " — " + category.getName() + " material supplied by Hari Om Enterprises.")
                .build();
    }

    private Category cat(String name) {
        return categoryRepository.findByName(name).orElseThrow();
    }

    private Brand br(String name) {
        return brandRepository.findByName(name).orElseThrow();
    }

    private void seedRetailers() {
        List<User> existingUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.USER)
                .toList();
        for (User user : existingUsers) {
            retailerTrackingService.ensureRetailerForUser(user);
        }
        if (existingUsers.isEmpty()) {
            seedDemoUsers();
            for (User user : userRepository.findAll().stream().filter(u -> u.getRole() == Role.USER).toList()) {
                retailerTrackingService.ensureRetailerForUser(user);
            }
        }
        // Update shop details for seeded retailers
        List<Retailer> retailers = retailerRepository.findAll();
        for (int i = 0; i < retailers.size(); i++) {
            Retailer r = retailers.get(i);
            if (r.getShopName() == null) {
                r.setShopName(demoShops.get(i % demoShops.size()));
                r.setCity(demoCities.get(i % demoCities.size()));
                r.setState("Maharashtra");
                r.setPincode(String.valueOf(400000 + i * 123));
                r.setGstNumber("27ABCDE" + (1234 + i) + "F1Z2");
                r.setPanNumber("ABCDP" + (1000 + i) + "K");
                r.setAddress(demoShops.get(i % demoShops.size()) + ", Shop No " + (i + 1) + ", Main Road");
                retailerRepository.save(r);
            }
        }
    }

    private void seedDemoUsers() {
        if (userRepository.count() > 0) return;
        List<String[]> demos = List.of(
                new String[]{"Rajesh Kumar", "rajesh.kumar@gmail.com", "9822011122", "Shree Cement Traders", "Mumbai"},
                new String[]{"Sunil Patil", "sunil.patil@gmail.com", "9822033344", "Patil Hardware Mart", "Pune"},
                new String[]{"Anil Gupta", "anil.gupta@gmail.com", "9822055566", "Gupta Building Materials", "Nagpur"},
                new String[]{"Vijay Singh", "vijay.singh@gmail.com", "9822077788", "Singh Construction Supplies", "Nashik"},
                new String[]{"Manoj Joshi", "manoj.joshi@gmail.com", "9822099900", "Joshi Traders", "Thane"}
        );
        for (String[] d : demos) {
            User user = User.builder()
                    .fullName(d[0])
                    .email(d[1])
                    .mobileNumber(d[2])
                    .companyName(d[3])
                    .password(passwordEncoder.encode("Retailer@123"))
                    .role(Role.USER)
                    .isActive(true)
                    .status(UserStatus.OFFLINE)
                    .build();
            userRepository.save(user);
        }
    }

    private void seedOrders() {
        if (orderRepository.count() > 0) return;
        List<Retailer> retailers = retailerRepository.findAll();
        if (retailers.isEmpty()) return;

        List<Product> products = productRepository.findAll();
        if (products.isEmpty()) return;

        ThreadLocalRandom rand = ThreadLocalRandom.current();
        String[] statuses = {"APPROVED", "SHIPPED", "DELIVERED", "DELIVERED", "PENDING"};
        String[] paymentStatuses = {"PAID", "PAID", "PAID", "PARTIAL", "PENDING"};
        String[] methods = {"CASH", "UPI", "BANK_TRANSFER", "CHEQUE", "UPI"};
        String[] reps = {"Rahul Sharma", "Suresh Patil", "Amit Verma", "Admin"};

        int totalOrders = 0;
        for (Retailer retailer : retailers) {
            int orderCount = rand.nextInt(18, 32);
            for (int o = 0; o < orderCount; o++) {
                LocalDateTime orderDate = LocalDateTime.now()
                        .minusDays(rand.nextInt(1, 360))
                        .minusHours(rand.nextInt(0, 10))
                        .minusMinutes(rand.nextInt(0, 60));

                CreateOrderRequest req = new CreateOrderRequest();
                req.setCustomerName(retailer.getUser().getFullName());
                req.setOrderDate(orderDate);
                req.setDeliveryDate(orderDate.toLocalDate().plusDays(rand.nextInt(3, 10)));
                req.setDeliveryAddress(retailer.getAddress() + ", " + retailer.getCity());
                req.setPaymentMethod(methods[rand.nextInt(methods.length)]);
                req.setSalesRepresentative(reps[rand.nextInt(reps.length)]);
                req.setStatus(statuses[rand.nextInt(statuses.length)]);
                req.setPaymentStatus(paymentStatuses[rand.nextInt(paymentStatuses.length)]);

                int itemCount = rand.nextInt(1, 4);
                List<OrderItemRequest> items = new ArrayList<>();
                Set<Integer> used = new HashSet<>();
                for (int i = 0; i < itemCount; i++) {
                    int idx = rand.nextInt(products.size());
                    if (!used.add(idx)) continue;
                    Product product = products.get(idx);
                    int qty = rand.nextInt(5, 150);
                    BigDecimal price = product.getPrice();
                    OrderItemRequest ir = new OrderItemRequest();
                    ir.setProductId(product.getId());
                    ir.setProductName(product.getProductName());
                    ir.setBrand(product.getBrand() != null ? product.getBrand().getName() : null);
                    ir.setCategory(product.getCategory() != null ? product.getCategory().getName() : null);
                    ir.setUnit(product.getUnit());
                    ir.setQuantity(qty);
                    ir.setPricePerUnit(price);
                    ir.setDiscount(BigDecimal.ZERO);
                    ir.setGst(new BigDecimal(18));
                    items.add(ir);
                }
                if (items.isEmpty()) continue;
                req.setItems(items);
                try {
                    retailerOrderService.createOrder(retailer.getId(), req);
                    totalOrders++;
                } catch (Exception e) {
                    log.warn("Skipped demo order for retailer {}: {}", retailer.getId(), e.getMessage());
                }
            }
        }
        log.info("Seeded {} demo orders.", totalOrders);
    }

    private static final List<String> demoShops = List.of(
            "Shree Cement Traders", "Patil Hardware Mart", "Gupta Building Materials",
            "Singh Construction Supplies", "Joshi Traders", "Om Sai Building Materials",
            "Mahavir Traders", "Durga Cement House", "Laxmi Hardware", "Shivam Supplies"
    );

    private static final List<String> demoCities = List.of(
            "Mumbai", "Pune", "Nagpur", "Nashik", "Thane", "Aurangabad", "Solapur", "Kolhapur", "Nanded", "Jalgaon"
    );
}
