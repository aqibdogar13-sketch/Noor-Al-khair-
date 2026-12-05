package com.example.data.local

import java.util.UUID

object DatabaseSeeder {

    suspend fun seedIfEmpty(dao: NoorDao) {
        if (dao.getUserCount() > 0) return
        seedAll(dao)
    }

    suspend fun resetAndSeed(dao: NoorDao) {
        dao.clearEvents()
        dao.clearOrders()
        dao.clearBranches()
        dao.clearUsers()
        seedAll(dao)
    }

    private suspend fun seedAll(dao: NoorDao) {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L

        val branches = listOf(
            BranchEntity(
                id = "br_dxb",
                code = "DXB-01",
                nameEn = "Dubai Al Quoz Hub",
                nameAr = "مركز دبي - القوز",
                emirateEn = "Dubai",
                emirateAr = "دبي",
                address = "Al Quoz Industrial Area 3, Street 14, Dubai"
            ),
            BranchEntity(
                id = "br_auh",
                code = "AUH-01",
                nameEn = "Abu Dhabi Mussafah Hub",
                nameAr = "مركز أبوظبي - مصفح",
                emirateEn = "Abu Dhabi",
                emirateAr = "أبوظبي",
                address = "Mussafah M-18, Plot 42, Abu Dhabi"
            ),
            BranchEntity(
                id = "br_shj",
                code = "SHJ-01",
                nameEn = "Sharjah Industrial Hub",
                nameAr = "مركز الشارقة الصناعي",
                emirateEn = "Sharjah",
                emirateAr = "الشارقة",
                address = "Industrial Area 6, Al Wahda Ext, Sharjah"
            ),
            BranchEntity(
                id = "br_aln",
                code = "ALN-01",
                nameEn = "Al Ain Oasis Hub",
                nameAr = "مركز العين - الواحة",
                emirateEn = "Al Ain",
                emirateAr = "العين",
                address = "Sanaiya District, Zayed Bin Sultan St, Al Ain"
            )
        )

        val users = listOf(
            UserEntity(
                id = "usr_admin_1",
                name = "Tariq Al Mansoori",
                email = "admin@nooralkhair.test",
                password = "ChangeMe123!",
                phone = "+971 50 111 2200",
                role = "admin",
                branchId = "br_dxb"
            ),
            UserEntity(
                id = "usr_driver_1",
                name = "Rashid Al Nuaimi",
                email = "driver@nooralkhair.test",
                password = "ChangeMe123!",
                phone = "+971 52 340 8811",
                role = "driver",
                vehicleInfo = "Toyota HiAce • DXB B-48210",
                branchId = "br_dxb"
            ),
            UserEntity(
                id = "usr_driver_2",
                name = "Khalid Al Suwaidi",
                email = "driver2@nooralkhair.test",
                password = "ChangeMe123!",
                phone = "+971 55 790 4412",
                role = "driver",
                vehicleInfo = "Nissan Urvan • AUH 7-19402",
                branchId = "br_auh"
            ),
            UserEntity(
                id = "usr_customer_1",
                name = "Amina Al Hashimi",
                email = "customer@nooralkhair.test",
                password = "ChangeMe123!",
                phone = "+971 56 812 9044",
                role = "customer",
                branchId = "br_dxb"
            )
        )

        val orders = listOf(
            OrderEntity(
                id = "ord_1001",
                trackingNumber = "NAK-DXB-1001",
                customerId = "usr_customer_1",
                customerName = "Amina Al Hashimi",
                customerPhone = "+971 56 812 9044",
                driverId = "usr_driver_1",
                driverName = "Rashid Al Nuaimi",
                driverPhone = "+971 52 340 8811",
                branchId = "br_dxb",
                branchNameEn = "Dubai Al Quoz Hub",
                branchNameAr = "مركز دبي - القوز",
                pickupAddress = "Jumeirah Lakes Towers, Cluster I, Office 1402",
                recipientName = "Mariam Al Maktoum",
                recipientPhone = "+971 50 932 1170",
                deliveryAddress = "Downtown Dubai, Boulevard Plaza T2, Reception",
                emirate = "Dubai",
                parcelDescription = "Signed Commercial Documents & Gift Box",
                weightKg = 1.8,
                codAmountAed = 145.0,
                notes = "Call 10 minutes before arrival at valet.",
                status = "OUT_FOR_DELIVERY",
                deliveryOtp = "482910",
                createdAtMillis = now - (5 * hour),
                updatedAtMillis = now - (1 * hour)
            ),
            OrderEntity(
                id = "ord_1002",
                trackingNumber = "NAK-DXB-1002",
                customerId = "usr_customer_1",
                customerName = "Amina Al Hashimi",
                customerPhone = "+971 56 812 9044",
                driverId = "usr_driver_1",
                driverName = "Rashid Al Nuaimi",
                driverPhone = "+971 52 340 8811",
                branchId = "br_shj",
                branchNameEn = "Sharjah Industrial Hub",
                branchNameAr = "مركز الشارقة الصناعي",
                pickupAddress = "Al Majaz 2, Corniche St, Tower 4",
                recipientName = "Faisal Al Qasimi",
                recipientPhone = "+971 54 221 7633",
                deliveryAddress = "Dubai Silicon Oasis, Cedre Villas G-18",
                emirate = "Dubai",
                parcelDescription = "Electronics Accessories (Fragile)",
                weightKg = 3.2,
                codAmountAed = 320.0,
                notes = "Fragile sticker required",
                status = "ASSIGNED",
                deliveryOtp = null,
                createdAtMillis = now - (3 * hour),
                updatedAtMillis = now - (2 * hour)
            ),
            OrderEntity(
                id = "ord_1003",
                trackingNumber = "NAK-AUH-1003",
                customerId = "usr_customer_1",
                customerName = "Amina Al Hashimi",
                customerPhone = "+971 56 812 9044",
                driverId = null,
                driverName = null,
                driverPhone = null,
                branchId = "br_auh",
                branchNameEn = "Abu Dhabi Mussafah Hub",
                branchNameAr = "مركز أبوظبي - مصفح",
                pickupAddress = "Al Reem Island, Shams Gate Tower, Apt 904",
                recipientName = "Saeed Al Dhaheri",
                recipientPhone = "+971 50 409 8821",
                deliveryAddress = "Khalifa City A, Sector SE-12, Villa 19",
                emirate = "Abu Dhabi",
                parcelDescription = "Artisan Oud & Perfume Set",
                weightKg = 2.4,
                codAmountAed = 0.0,
                notes = "Prepaid order — keep out of direct sunlight",
                status = "PENDING",
                deliveryOtp = null,
                createdAtMillis = now - (1 * hour),
                updatedAtMillis = now - (1 * hour)
            ),
            OrderEntity(
                id = "ord_1004",
                trackingNumber = "NAK-DXB-1004",
                customerId = "usr_customer_1",
                customerName = "Amina Al Hashimi",
                customerPhone = "+971 56 812 9044",
                driverId = "usr_driver_2",
                driverName = "Khalid Al Suwaidi",
                driverPhone = "+971 55 790 4412",
                branchId = "br_aln",
                branchNameEn = "Al Ain Oasis Hub",
                branchNameAr = "مركز العين - الواحة",
                pickupAddress = "Dubai Design District, Bldg 7, Studio 204",
                recipientName = "Noura Al Kaabi",
                recipientPhone = "+971 58 614 2209",
                deliveryAddress = "Al Jimi District, Al Ain, Villa 7",
                emirate = "Al Ain",
                parcelDescription = "Tailored Abaya Parcel",
                weightKg = 1.1,
                codAmountAed = 450.0,
                notes = "Delivered to security desk with OTP",
                status = "DELIVERED",
                deliveryOtp = "739204",
                createdAtMillis = now - (26 * hour),
                updatedAtMillis = now - (18 * hour)
            )
        )

        val events = listOf(
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1001",
                status = "PENDING",
                noteEn = "Parcel order created by customer",
                noteAr = "تم إنشاء طلب الشحنة بواسطة العميل",
                actorName = "Amina Al Hashimi",
                timestampMillis = now - (5 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1001",
                status = "ASSIGNED",
                noteEn = "Assigned to courier Rashid Al Nuaimi",
                noteAr = "تم التعيين للسائق راشد النعيمي",
                actorName = "Tariq Al Mansoori",
                timestampMillis = now - (4 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1001",
                status = "PICKED_UP",
                noteEn = "Parcel collected from JLT Cluster I",
                noteAr = "تم استلام الطرد من أبراج بحيرات جميرا",
                actorName = "Rashid Al Nuaimi",
                timestampMillis = now - (3 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1001",
                status = "OUT_FOR_DELIVERY",
                noteEn = "Out for delivery — verification OTP issued",
                noteAr = "الشحنة خرجت للتوصيل — تم إصدار رمز التحقق",
                actorName = "Rashid Al Nuaimi",
                timestampMillis = now - (1 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1002",
                status = "PENDING",
                noteEn = "Parcel booking registered",
                noteAr = "تم تسجيل حجز الشحنة",
                actorName = "Amina Al Hashimi",
                timestampMillis = now - (3 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1002",
                status = "ASSIGNED",
                noteEn = "Dispatched to Rashid Al Nuaimi",
                noteAr = "تم التوجيه إلى السائق راشد النعيمي",
                actorName = "Tariq Al Mansoori",
                timestampMillis = now - (2 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1003",
                status = "PENDING",
                noteEn = "Awaiting dispatcher driver assignment",
                noteAr = "بانتظار تعيين سائق من قسم التوزيع",
                actorName = "Amina Al Hashimi",
                timestampMillis = now - (1 * hour)
            ),
            OrderEventEntity(
                id = UUID.randomUUID().toString(),
                orderId = "ord_1004",
                status = "DELIVERED",
                noteEn = "OTP verified and parcel handed over",
                noteAr = "تم التحقق من رمز التسليم وتسليم الطرد",
                actorName = "Khalid Al Suwaidi",
                timestampMillis = now - (18 * hour)
            )
        )

        dao.insertBranches(branches)
        dao.insertUsers(users)
        dao.insertOrders(orders)
        dao.insertEvents(events)
    }
}
