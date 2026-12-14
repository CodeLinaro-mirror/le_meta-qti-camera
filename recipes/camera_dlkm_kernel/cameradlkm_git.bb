DESCRIPTION = "QTI Camera drivers"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COREBASE}/meta/files/common-licenses/${LICENSE};md5=801f80980d171dd6425610833a22dbe6"
inherit linux-kernel-base deploy
PR = "r0"

DEPENDS += "virtual/kernel"
# DEPENDS += "mmrm-kernel"

FILESEXTRAPATHS:prepend := "${WORKSPACE}:"
SRC_URI += "file://vendor/qcom/opensource/camera-kernel/"
SRC_URI += "file://vendor/qcom/opensource/camera-kernel/camera-kernel.rules"

S = "${UNPACKDIR}/vendor/qcom/opensource/camera-kernel"
CAMERA_OUTPUT_DIR = "${WORKDIR}/out/${KERNEL_DEFCONFIG}/camera-kernel"
CAMERA_UAPI_DIR = "${S}"
CAMERA_DDK_ARGS = "ENABLE_DDK_BUILD=true TARGET_BOARD_PLATFORM=${TARGET_BOARD_PLATFORM} VARIANT=${@('${KERNEL_VARIANT}').replace('_', '-')}"

KERNEL_VERSION = "${@get_kernelversion_file("${STAGING_KERNEL_BUILDDIR}")}"
EXT_MODULES = "${@os.path.relpath("${S}", "${KERNEL_PLATFORM_PATH}")}"

do_configure[noexec] = "1"

do_compile[depends] += "virtual/kernel:do_shared_workdir"
do_compile[cleandirs] += "${WORKDIR}/out/${KERNEL_DEFCONFIG}"
do_compile() {
    cd ${KERNEL_PLATFORM_PATH}
    BUILD_CONFIG=soc-repo/${KERNEL_CONFIG} \
    EXT_MODULES=${EXT_MODULES} \
    KERNEL_KIT=${KERNEL_PREBUILT_PATH} \
    OUT_DIR=${WORKDIR}/out/${KERNEL_DEFCONFIG} \
    MODULE_OUT=${CAMERA_OUTPUT_DIR} \
    INPLACE_COMPILE=y \
    KERNEL_UAPI_HEADERS_DIR=${STAGING_KERNEL_BUILDDIR} \
    MODULE_CAMERA=m \
    ${CAMERA_DDK_ARGS} \
    KBUILD_EXTRA_SYMBOLS=${STAGING_DIR_HOST}/lib/modules/${KERNEL_VERSION}/Module.symvers \
    ./build/build_module.sh
}

do_install() {
    install -d ${D}${base_libdir}/modules/${KERNEL_VERSION}
    install -m 0755 ${CAMERA_OUTPUT_DIR}/camera.ko -D ${D}${base_libdir}/modules/${KERNEL_VERSION}

    install -m 0755 ${CAMERA_OUTPUT_DIR}/Module.symvers -D ${D}${base_libdir}/modules/${KERNEL_VERSION}/camera-kernel/Module.symvers

    install -d ${D}/usr/include/media
    install -m 0755 ${CAMERA_UAPI_DIR}/include/uapi/camera/media/*.h -D ${D}${includedir}/media/
    install -d ${D}${includedir}/dt-bindings
    install -m 0644 ${S}/dt-bindings/msm-camera.h ${D}${includedir}/dt-bindings/msm-camera.h
    install -m 0644 ${S}/camera-kernel.rules -D ${D}${sysconfdir}/udev/rules.d/camera-kernel.rules

}

FILES:${PN} += "${sysconfdir}/*"
FILES:${PN} += "${base_libdir}/modules/${KERNEL_VERSION}/*"
FILES:${PN} += "${includedir}/dt-bindings/msm-camera.h"

do_deploy() {
    install -d ${DEPLOYDIR}/kernel_modules
    cp -rp ${CAMERA_OUTPUT_DIR}/camera.ko ${DEPLOYDIR}/kernel_modules
}
addtask do_deploy after do_install
