package app.tuxguitar.util.update;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Pure-Java RFC 8032 Ed25519 signature verifier with zero third-party dependencies.
 * Works identically on Android API 24+ and Desktop JDK 8/11/17/21.
 */
public final class TGEd25519Verifier {

	private static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
	private static final BigInteger L = BigInteger.ONE.shiftLeft(252)
			.add(new BigInteger("27742317777372353535851937790883648493"));
	private static final BigInteger D = new BigInteger("-121665")
			.multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P);
	private static final BigInteger I = BigInteger.valueOf(2)
			.modPow(P.subtract(BigInteger.ONE).divide(BigInteger.valueOf(4)), P);

	private static final BigInteger BY = BigInteger.valueOf(4)
			.multiply(BigInteger.valueOf(5).modInverse(P)).mod(P);
	private static final BigInteger BX = recoverX(BY, false);
	private static final BigInteger[] BASE = toExtended(BX, BY);
	private static final BigInteger[] IDENTITY = new BigInteger[] {
			BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO
	};

	private TGEd25519Verifier() {
	}

	public static boolean verify(byte[] publicKey32, byte[] message, byte[] signature64) {
		if (publicKey32 == null || publicKey32.length != 32
				|| message == null
				|| signature64 == null || signature64.length != 64) {
			return false;
		}
		try {
			BigInteger[] A = decodePoint(publicKey32);
			if (A == null) {
				return false;
			}
			byte[] rEnc = Arrays.copyOfRange(signature64, 0, 32);
			byte[] sEnc = Arrays.copyOfRange(signature64, 32, 64);

			BigInteger[] R = decodePoint(rEnc);
			if (R == null) {
				return false;
			}
			BigInteger S = decodeLittleEndian(sEnc);
			if (S.signum() < 0 || S.compareTo(L) >= 0) {
				return false;
			}

			MessageDigest sha512 = MessageDigest.getInstance("SHA-512");
			sha512.update(rEnc);
			sha512.update(publicKey32);
			sha512.update(message);
			BigInteger h = decodeLittleEndian(sha512.digest()).mod(L);

			BigInteger[] left = scalarMult(BASE, S);
			BigInteger[] right = pointAdd(R, scalarMult(A, h));
			return pointEquals(left, right);
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static BigInteger[] toExtended(BigInteger x, BigInteger y) {
		return new BigInteger[] { x, y, BigInteger.ONE, x.multiply(y).mod(P) };
	}

	private static BigInteger decodeLittleEndian(byte[] b) {
		byte[] rev = new byte[b.length];
		for (int i = 0; i < b.length; i++) {
			rev[i] = b[b.length - 1 - i];
		}
		return new BigInteger(1, rev);
	}

	private static BigInteger[] decodePoint(byte[] enc) {
		byte[] copy = Arrays.copyOf(enc, enc.length);
		boolean xSign = (copy[31] & 0x80) != 0;
		copy[31] &= 0x7F;
		BigInteger y = decodeLittleEndian(copy);
		if (y.compareTo(P) >= 0) {
			return null;
		}
		BigInteger x = recoverX(y, xSign);
		if (x == null) {
			return null;
		}
		return toExtended(x, y);
	}

	private static BigInteger recoverX(BigInteger y, boolean xSign) {
		BigInteger y2 = y.multiply(y).mod(P);
		BigInteger u = y2.subtract(BigInteger.ONE).mod(P);
		BigInteger v = D.multiply(y2).add(BigInteger.ONE).mod(P);
		BigInteger x2 = u.multiply(v.modInverse(P)).mod(P);
		if (x2.equals(BigInteger.ZERO)) {
			return xSign ? null : BigInteger.ZERO;
		}
		BigInteger exp = P.add(BigInteger.valueOf(3)).divide(BigInteger.valueOf(8));
		BigInteger x = x2.modPow(exp, P);
		if (!x.multiply(x).subtract(x2).mod(P).equals(BigInteger.ZERO)) {
			x = x.multiply(I).mod(P);
		}
		if (!x.multiply(x).subtract(x2).mod(P).equals(BigInteger.ZERO)) {
			return null;
		}
		if (x.testBit(0) != xSign) {
			x = P.subtract(x).mod(P);
		}
		return x;
	}

	private static BigInteger[] pointAdd(BigInteger[] p1, BigInteger[] p2) {
		BigInteger x1 = p1[0], y1 = p1[1], z1 = p1[2], t1 = p1[3];
		BigInteger x2 = p2[0], y2 = p2[1], z2 = p2[2], t2 = p2[3];

		BigInteger a = y1.subtract(x1).multiply(y2.subtract(x2)).mod(P);
		BigInteger b = y1.add(x1).multiply(y2.add(x2)).mod(P);
		BigInteger c = BigInteger.valueOf(2).multiply(t1).multiply(t2).multiply(D).mod(P);
		BigInteger dd = BigInteger.valueOf(2).multiply(z1).multiply(z2).mod(P);
		BigInteger e = b.subtract(a).mod(P);
		BigInteger f = dd.subtract(c).mod(P);
		BigInteger g = dd.add(c).mod(P);
		BigInteger h = b.add(a).mod(P);

		BigInteger x3 = e.multiply(f).mod(P);
		BigInteger y3 = g.multiply(h).mod(P);
		BigInteger t3 = e.multiply(h).mod(P);
		BigInteger z3 = f.multiply(g).mod(P);
		return new BigInteger[] { x3, y3, z3, t3 };
	}

	private static BigInteger[] scalarMult(BigInteger[] point, BigInteger scalar) {
		BigInteger[] res = IDENTITY;
		BigInteger[] addend = point;
		int bitLen = scalar.bitLength();
		for (int i = 0; i < bitLen; i++) {
			if (scalar.testBit(i)) {
				res = pointAdd(res, addend);
			}
			addend = pointAdd(addend, addend);
		}
		return res;
	}

	private static boolean pointEquals(BigInteger[] p1, BigInteger[] p2) {
		BigInteger x1z2 = p1[0].multiply(p2[2]).mod(P);
		BigInteger x2z1 = p2[0].multiply(p1[2]).mod(P);
		BigInteger y1z2 = p1[1].multiply(p2[2]).mod(P);
		BigInteger y2z1 = p2[1].multiply(p1[2]).mod(P);
		return x1z2.equals(x2z1) && y1z2.equals(y2z1);
	}
}
