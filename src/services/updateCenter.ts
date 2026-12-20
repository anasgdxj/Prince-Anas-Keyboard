import type { PublishedRelease } from '../types';

const RELEASE_API = 'https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest';

function isTrustedReleaseUrl(value: string): boolean {
  try {
    const uri = new URL(value);
    return (
      uri.protocol === 'https:' &&
      (uri.hostname === 'github.com' || uri.hostname === 'www.github.com') &&
      uri.pathname.startsWith('/anasgdxj/Prince-Anas-Keyboard/releases/')
    );
  } catch {
    return false;
  }
}

function isTrustedApkUrl(value: string): boolean {
  try {
    const uri = new URL(value);
    return (
      uri.protocol === 'https:' &&
      uri.hostname === 'github.com' &&
      uri.pathname.startsWith('/anasgdxj/Prince-Anas-Keyboard/releases/download/')
    );
  } catch {
    return false;
  }
}

export function compareReleaseVersions(remote: string, installed: string): number {
  const parts = (value: string): number[] => {
    const cleaned = value.replace(/^[vV]/, '');
    const matches = cleaned.match(/[0-9]+/g);
    if (!matches) return [];
    return matches.slice(0, 8).map((part) => Number.parseInt(part, 10)).filter(Number.isFinite);
  };

  const remoteParts = parts(remote);
  const installedParts = parts(installed);
  if (remoteParts.length === 0 || installedParts.length === 0) return 0;

  const length = Math.max(remoteParts.length, installedParts.length);
  for (let index = 0; index < length; index += 1) {
    const left = remoteParts[index] ?? 0;
    const right = installedParts[index] ?? 0;
    if (left !== right) return left < right ? -1 : 1;
  }
  return 0;
}

export async function fetchLatestRelease(): Promise<PublishedRelease | null> {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 10000);

  try {
    const response = await fetch(RELEASE_API, {
      method: 'GET',
      signal: controller.signal,
      headers: {
        Accept: 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28',
      },
    });

    if (response.status === 404) return null;
    if (!response.ok) {
      if (response.status === 403) {
        throw new Error('وصل طلب التحقق إلى حد GitHub المؤقت. حاول لاحقاً.');
      }
      if (response.status === 503) {
        throw new Error('خدمة GitHub غير متاحة حالياً.');
      }
      throw new Error(`تعذر التحقق من التحديثات. رمز الخادم: ${response.status}`);
    }

    const root = (await response.json()) as Record<string, unknown>;
    const tag = typeof root.tag_name === 'string' ? root.tag_name.trim() : '';
    const pageUrl = typeof root.html_url === 'string' ? root.html_url.trim() : '';

    if (!tag || !isTrustedReleaseUrl(pageUrl)) {
      throw new Error('بيانات الإصدار المنشور غير مكتملة أو غير موثوقة.');
    }

    let apkAssetName: string | null = null;
    let apkAssetSize: number | null = null;
    let apkAssetUrl: string | null = null;

    if (Array.isArray(root.assets)) {
      for (const rawAsset of root.assets) {
        if (typeof rawAsset !== 'object' || rawAsset === null) continue;
        const asset = rawAsset as Record<string, unknown>;
        const name = typeof asset.name === 'string' ? asset.name : '';
        const size = typeof asset.size === 'number' ? asset.size : 0;
        if (name.toLowerCase().endsWith('.apk') && size > 0) {
          apkAssetName = name;
          apkAssetSize = size;
          const url =
            typeof asset.browser_download_url === 'string' ? asset.browser_download_url.trim() : '';
          if (isTrustedApkUrl(url)) {
            apkAssetUrl = url;
          }
          break;
        }
      }
    }

    const body = typeof root.body === 'string' ? root.body : '';
    return {
      tagName: tag,
      title: typeof root.name === 'string' && root.name.trim() ? root.name.trim() : tag,
      pageUrl,
      publishedAt: typeof root.published_at === 'string' ? root.published_at : '',
      summary: body.replace(/[\r\t]/g, ' ').trim().slice(0, 700),
      apkAssetName,
      apkAssetSize,
      apkAssetUrl,
    };
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw new Error('انتهت مهلة الاتصال بخدمة GitHub.');
    }
    throw error instanceof Error ? error : new Error('تعذر فحص التحديثات.');
  } finally {
    window.clearTimeout(timeout);
  }
}
