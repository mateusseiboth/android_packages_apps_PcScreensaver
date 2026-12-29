# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# The PC's screensaver. Inherit from a product makefile:
#   $(call inherit-product-if-exists, packages/apps/PcScreensaver/pc_screensaver.mk)

PRODUCT_PACKAGES += \
    PcScreensaver \
    PcScreensaverFrameworkOverlay
