#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

RF="$HOME/.rootforge"
BIN="$RF/bin"
SRC="$RF/src"
LOG="$RF/logs"
APPLE_NORMAL="$RF/apple-android"
APPLE_RECOVERY="$RF/apple-recovery"
MARK="$RF/state"

mkdir -p "$BIN" "$SRC" "$LOG" "$APPLE_NORMAL" "$APPLE_RECOVERY" "$MARK"

LOGFILE="$LOG/ios-fd-install-$(date +%Y%m%d-%H%M%S).log"
exec > >(tee -a "$LOGFILE") 2>&1

status() {
    printf '[%s] %s\n' "$(date '+%H:%M:%S')" "$*"
}

status "ROOTFORGE iOS FD transport install starting"

if [ "${ROOTFORGE_OFFLINE:-0}" != "1" ]; then
    pkg update -y
else
    status "Offline mode: skipping pkg update"
fi

for P in \
    git clang make autoconf automake libtool pkg-config \
    libusb libplist libimobiledevice-glue readline \
    netcat-openbsd python
do
    if apt-cache show "$P" >/dev/null 2>&1; then
        pkg install -y "$P"
    fi
done

status "Building Android USB FD identifier"

cat > "$SRC/rootforge-ios-usb-ident.c" <<'EOF'
#include <stdio.h>
#include <stdlib.h>
#include <stdint.h>
#include <string.h>
#include <libusb.h>

static void print_string(
    libusb_device_handle *h,
    uint8_t idx,
    const char *key
) {
    unsigned char buf[256];
    memset(buf, 0, sizeof(buf));

    if (!idx) {
        printf("%s=\n", key);
        return;
    }

    int r = libusb_get_string_descriptor_ascii(
        h, idx, buf, sizeof(buf)-1
    );

    if (r >= 0)
        printf("%s=%s\n", key, buf);
    else
        printf("%s=\n", key);
}

int main(void)
{
    const char *s = getenv("TERMUX_USB_FD");

    if (!s || !*s)
        return 10;

#ifdef LIBUSB_OPTION_WEAK_AUTHORITY
    libusb_set_option(
        NULL,
        LIBUSB_OPTION_WEAK_AUTHORITY
    );
#endif

    if (libusb_init(NULL) != LIBUSB_SUCCESS)
        return 11;

    libusb_device_handle *h = NULL;
    long fd = strtol(s, NULL, 10);

    int r = libusb_wrap_sys_device(
        NULL,
        (intptr_t)fd,
        &h
    );

    if (r != LIBUSB_SUCCESS || !h)
        return 12;

    struct libusb_device_descriptor d;

    r = libusb_get_device_descriptor(
        libusb_get_device(h),
        &d
    );

    if (r != LIBUSB_SUCCESS) {
        libusb_close(h);
        libusb_exit(NULL);
        return 13;
    }

    printf("ANDROID_USB_FD=OK\n");
    printf("VID=%04x\n", d.idVendor);
    printf("PID=%04x\n", d.idProduct);

    print_string(h, d.iManufacturer, "MANUFACTURER");
    print_string(h, d.iProduct, "PRODUCT");

    libusb_close(h);
    libusb_exit(NULL);
    return 0;
}
EOF

clang \
    "$SRC/rootforge-ios-usb-ident.c" \
    -O2 \
    -o "$BIN/rootforge-ios-usb-ident" \
    $(pkg-config --cflags --libs libusb-1.0)

chmod +x "$BIN/rootforge-ios-usb-ident"

status "Building FD-aware usbmuxd"

MUXSRC="$SRC/usbmuxd-android-fd"
rm -rf "$MUXSRC"

if [ "${ROOTFORGE_OFFLINE:-0}" = "1" ] && \
   [ -d "${ROOTFORGE_OFFLINE_PACK:-}/src/usbmuxd-android-fd-seed" ]; then
    cp -a "${ROOTFORGE_OFFLINE_PACK}/src/usbmuxd-android-fd-seed" "$MUXSRC"
else
    git clone --depth=1 \
        https://github.com/libimobiledevice/usbmuxd.git \
        "$MUXSRC"
fi

cd "$MUXSRC"

python - <<'PY'
from pathlib import Path

p = Path("src/usb.c")
s = p.read_text()

anchor = "static int device_hotplug = 1;"
if anchor not in s:
    raise SystemExit("ERROR: usbmuxd global anchor missing")

globals_patch = r'''
static libusb_device_handle *termux_usb_handle = NULL;
static libusb_device *termux_usb_device = NULL;
static int termux_usb_fd_mode = 0;
'''

s = s.replace(anchor, anchor + globals_patch, 1)

start = s.find("static int usb_device_add(libusb_device* dev)")
end = s.find("\nint usb_discover(void)", start)

if start < 0 or end < 0:
    raise SystemExit("ERROR: usb_device_add boundaries missing")

func = s[start:end]

if "libusb_device_handle *handle;" not in func:
    raise SystemExit("ERROR: local usbmuxd handle missing")

func = func.replace(
    "libusb_device_handle *handle;",
    "libusb_device_handle *handle = NULL;",
    1
)

old_open = '''if((res = libusb_open(dev, &handle)) != 0) {
		usbmuxd_log(LL_WARNING, "Could not open device %d-%d: %s", bus, address, libusb_error_name(res));
		return -1;
	}'''

new_open = '''if (termux_usb_fd_mode &&
	    termux_usb_handle &&
	    dev == termux_usb_device) {
		handle = termux_usb_handle;
		termux_usb_handle = NULL;
		usbmuxd_log(
		    LL_NOTICE,
		    "Using Android-granted TERMUX_USB_FD device handle"
		);
	} else if((res = libusb_open(dev, &handle)) != 0) {
		usbmuxd_log(
		    LL_WARNING,
		    "Could not open device %d-%d: %s",
		    bus,
		    address,
		    libusb_error_name(res)
		);
		return -1;
	}'''

if old_open not in func:
    raise SystemExit("ERROR: usbmuxd libusb_open block missing")

func = func.replace(old_open, new_open, 1)
s = s[:start] + func + s[end:]

start = s.find("int usb_init(void)")
if start < 0:
    raise SystemExit("ERROR: usb_init missing")

needle = "\tres = libusb_init(NULL);"
pos = s.find(needle, start)
if pos < 0:
    raise SystemExit("ERROR: libusb_init call missing")

preinit = r'''	const char *termux_fd_env = getenv("TERMUX_USB_FD");
#ifdef LIBUSB_OPTION_WEAK_AUTHORITY
	if (termux_fd_env && *termux_fd_env) {
		libusb_set_option(NULL, LIBUSB_OPTION_WEAK_AUTHORITY);
	}
#endif
'''

s = s[:pos] + preinit + s[pos:]

start = s.find("int usb_init(void)")
needle2 = "\tcollection_init(&device_list);"
pos = s.find(needle2, start)
if pos < 0:
    raise SystemExit("ERROR: collection_init missing")

insert_at = pos + len(needle2)

fd_block = r'''
	if (termux_fd_env && *termux_fd_env) {
		char *endp = NULL;
		long termux_fd = strtol(termux_fd_env, &endp, 10);

		if (!endp || *endp != '\0' || termux_fd < 0) {
			usbmuxd_log(
			    LL_FATAL,
			    "Invalid TERMUX_USB_FD value '%s'",
			    termux_fd_env
			);
			return -1;
		}

		res = libusb_wrap_sys_device(
		    NULL,
		    (intptr_t)termux_fd,
		    &termux_usb_handle
		);

		if (res != LIBUSB_SUCCESS || !termux_usb_handle) {
			usbmuxd_log(
			    LL_FATAL,
			    "libusb_wrap_sys_device failed: %s",
			    libusb_error_name(res)
			);
			return -1;
		}

		termux_usb_device =
			libusb_get_device(termux_usb_handle);

		if (!termux_usb_device) {
			libusb_close(termux_usb_handle);
			termux_usb_handle = NULL;
			return -1;
		}

		termux_usb_fd_mode = 1;
		device_polling = 0;
		device_hotplug = 0;

		if (usb_device_add(termux_usb_device) < 0) {
			if (termux_usb_handle) {
				libusb_close(termux_usb_handle);
				termux_usb_handle = NULL;
			}
			return -1;
		}

		usbmuxd_log(
		    LL_NOTICE,
		    "TERMUX_USB_FD transport initialized"
		);

		return 0;
	}
'''

s = s[:insert_at] + fd_block + s[insert_at:]
p.write_text(s)
print("Patched usbmuxd")
PY

make distclean >/dev/null 2>&1 || true

./autogen.sh \
    --prefix="$APPLE_NORMAL" \
    --without-preflight \
    --without-systemd \
    --with-udevrulesdir="$APPLE_NORMAL/share/udev/rules.d"

make -j1
make install

test -x "$APPLE_NORMAL/sbin/usbmuxd"

status "Building FD-aware libirecovery"

IRECSRC="$SRC/libirecovery-android-fd"
rm -rf "$IRECSRC"

if [ "${ROOTFORGE_OFFLINE:-0}" = "1" ] && \
   [ -d "${ROOTFORGE_OFFLINE_PACK:-}/src/libirecovery-android-fd-seed" ]; then
    cp -a "${ROOTFORGE_OFFLINE_PACK}/src/libirecovery-android-fd-seed" "$IRECSRC"
else
    git clone --depth=1 \
        https://github.com/libimobiledevice/libirecovery.git \
        "$IRECSRC"
fi

cd "$IRECSRC"

python - <<'PY'
from pathlib import Path

p = Path("src/libirecovery.c")
s = p.read_text()

if "#include <strings.h>" not in s:
    s = s.replace(
        "#include <string.h>",
        "#include <string.h>\n#include <strings.h>",
        1
    )

old_init = "\tlibusb_init(&libirecovery_context);"
if old_init not in s:
    raise SystemExit("ERROR: libirecovery init anchor missing")

new_init = r'''	const char *termux_usb_fd_env_init = getenv("TERMUX_USB_FD");
#ifdef LIBUSB_OPTION_WEAK_AUTHORITY
	if (termux_usb_fd_env_init && *termux_usb_fd_env_init) {
		libusb_set_option(NULL, LIBUSB_OPTION_WEAK_AUTHORITY);
	}
#endif
	libusb_init(&libirecovery_context);'''

s = s.replace(old_init, new_init, 1)

anchor = r'''static irecv_error_t libusb_open_with_ecid(irecv_client_t* pclient, uint64_t ecid)
{
	irecv_error_t ret = IRECV_E_UNABLE_TO_CONNECT;'''

if anchor not in s:
    raise SystemExit("ERROR: libusb_open_with_ecid anchor missing")

replacement = r'''static irecv_error_t libusb_open_with_ecid(irecv_client_t* pclient, uint64_t ecid)
{
	irecv_error_t ret = IRECV_E_UNABLE_TO_CONNECT;

	const char *termux_fd_env = getenv("TERMUX_USB_FD");
	if (termux_fd_env && *termux_fd_env) {
		char *endp = NULL;
		long termux_fd = strtol(termux_fd_env, &endp, 10);

		if (!endp || *endp != '\0' || termux_fd < 0) {
			return IRECV_E_INVALID_INPUT;
		}

		struct libusb_device_handle *usb_handle = NULL;

		int libusb_error = libusb_wrap_sys_device(
			libirecovery_context,
			(intptr_t)termux_fd,
			&usb_handle
		);

		if (libusb_error != LIBUSB_SUCCESS || !usb_handle) {
			return IRECV_E_UNABLE_TO_CONNECT;
		}

		libusb_device *usb_device =
			libusb_get_device(usb_handle);

		if (!usb_device) {
			libusb_close(usb_handle);
			return IRECV_E_UNABLE_TO_CONNECT;
		}

		struct libusb_device_descriptor usb_descriptor;

		libusb_error = libusb_get_device_descriptor(
			usb_device,
			&usb_descriptor
		);

		if (libusb_error != LIBUSB_SUCCESS) {
			libusb_close(usb_handle);
			return IRECV_E_UNABLE_TO_CONNECT;
		}

		if (usb_descriptor.idVendor != APPLE_VENDOR_ID) {
			libusb_close(usb_handle);
			return IRECV_E_NO_DEVICE;
		}

		switch (usb_descriptor.idProduct) {
			case IRECV_K_RECOVERY_MODE_1:
			case IRECV_K_RECOVERY_MODE_2:
			case IRECV_K_RECOVERY_MODE_3:
			case IRECV_K_RECOVERY_MODE_4:
			case IRECV_K_WTF_MODE:
			case IRECV_K_DFU_MODE:
			case IRECV_K_PORT_DFU_MODE:
			case KIS_PRODUCT_ID:
				break;
			default:
				libusb_close(usb_handle);
				return IRECV_E_NO_DEVICE;
		}

		if (ecid == IRECV_K_WTF_MODE) {
			if (usb_descriptor.idProduct != IRECV_K_WTF_MODE) {
				libusb_close(usb_handle);
				return IRECV_E_NO_DEVICE;
			}
			ecid = 0;
		}

		if ((ecid != 0) &&
		    (usb_descriptor.idProduct == IRECV_K_WTF_MODE)) {
			libusb_close(usb_handle);
			return IRECV_E_NO_DEVICE;
		}

		return libusb_usb_open_handle_with_descriptor_and_ecid(
			pclient,
			usb_handle,
			&usb_descriptor,
			ecid
		);
	}'''

s = s.replace(anchor, replacement, 1)
p.write_text(s)
print("Patched libirecovery")
PY

./autogen.sh \
    --prefix="$APPLE_RECOVERY" \
    --disable-static

make -j1
make install

test -x "$APPLE_RECOVERY/bin/irecovery"

status "Installing ROOTFORGE iOS FD wrappers"

touch "$MARK/ios-fd-installed"

status "DONE: iOS normal + Recovery/DFU FD engines installed"
status "LOG: $LOGFILE"
