"""Resmin yalnızca bozuk yerini yeniden çizdirir (SDXL, maske dışı her adımda asıl resme döner).
Kullanım (çalışma klasöründe, sdxl/ ve art/ varken): python3 onar.py [anahtar …]   Çıktı: onar/<anahtar>_<deneme>.png"""
import torch, time, os, sys, numpy as np, cv2
from PIL import Image
from diffusers import StableDiffusionXLPipeline, DPMSolverMultistepScheduler
STYLE = ", highly detailed realistic digital painting, crisp clean edges, rich harmonious colors, sharp focus"
NEG = "text, watermark, blurry, noise, low quality, deformed, disfigured, extra limbs, extra legs, fused legs, bad anatomy, frame, border"
r = lambda a, b, c, d: [(a, b), (c, b), (c, d), (a, d)]
# anahtar: (bölüm, maske çokgenleri [832x1216], kare bağlam (x, y, kenar), sabit tutulan adım, istem)
I = {
 "22": (22, [[(225, 760), (330, 745), (440, 745), (440, 960), (225, 960)]], (110, 560, 480), 6, "galloping grey horse, two separate bent front legs with two hooves, splashing sea water and sand"),
 "34": (34, [r(192, 145, 278, 245), r(528, 145, 614, 245)], (152, 70, 500), 5, "front view of an asian elephant head, smooth rounded grey forehead and big ears, no horns"),
 "35": (35, [r(262, 925, 352, 1028), r(362, 925, 446, 1032)], (170, 760, 400), 1, "empty brown leather armchair front with short wooden legs on a carpet, warm light, no animals"),
 "37a": (37, [r(250, 830, 408, 1012)], (120, 700, 440), 1, "colorful coral reef with blue and purple corals, deep blue water"),
 "47": (47, [[(258, 955), (285, 958), (312, 990), (318, 1080), (250, 1080), (252, 1000)]], (110, 780, 400), 1, "round wooden carousel platform floor and golden steps, dark navy night, no legs"),
}
if __name__ == "__main__":
    torch.set_num_threads(4)
    p = StableDiffusionXLPipeline.from_pretrained("./sdxl", local_files_only=True, torch_dtype=torch.bfloat16)
    p.scheduler = DPMSolverMultistepScheduler.from_config(p.scheduler.config, use_karras_sigmas=True, algorithm_type="dpmsolver++")
    p.unet.to(memory_format=torch.channels_last); p.vae.to(torch.float32); p.vae.config.force_upcast = False; p.vae.enable_tiling(); p.set_progress_bar_config(disable=True)
    N, CUT, K = 20, 12, 768; sf = p.vae.config.scaling_factor
    for tur in range(int(os.environ.get("TUR", 3))):
        for ad in (sys.argv[1:] or I):
            no, pol, (x, y, e), sabit, ist = I[ad]; f = f"onar/{ad}_{tur}.png"
            if os.path.exists(f): continue
            t0 = time.time(); src = cv2.imread(f"art/B{no:02d}.png"); m = np.zeros(src.shape[:2], np.uint8)
            for q in pol: cv2.fillPoly(m, [np.array(q, np.int32)], 255)
            kr = cv2.resize(src[y:y + e, x:x + e], (K, K), interpolation=cv2.INTER_CUBIC); mk = cv2.resize(m[y:y + e, x:x + e], (K, K))
            with torch.no_grad(): z0 = p.vae.encode(torch.from_numpy(kr[..., ::-1].copy()).float().permute(2, 0, 1)[None] / 127.5 - 1).latent_dist.mean * sf
            M = torch.nn.functional.max_pool2d(torch.from_numpy(mk).float()[None, None] / 255, 8); g = torch.Generator().manual_seed(500 + tur * 7 + no)
            eps = torch.randn(z0.shape, generator=g)
            def cb(pipe, i, t, kw):
                if i == CUT:
                    pipe._guidance_scale = 0.0
                    for k in ("prompt_embeds", "add_text_embeds", "add_time_ids"): kw[k] = kw[k].chunk(2)[-1]
                s = float(pipe.scheduler.sigmas[i + 1]); a = 1 / (s * s + 1) ** .5; asil = a * z0 + a * s * eps; z = kw["latents"]
                mm = M * 0 if i < sabit else M; kw["latents"] = (mm * z.float() + (1 - mm) * asil).to(z.dtype); return kw
            lat = p(ist + STYLE, negative_prompt=NEG, width=K, height=K, num_inference_steps=N, guidance_scale=6.5, generator=g, output_type="latent",
                    callback_on_step_end=cb, callback_on_step_end_tensor_inputs=["latents", "prompt_embeds", "add_text_embeds", "add_time_ids"]).images
            with torch.no_grad(): im = p.vae.decode(lat.float() / sf).sample[0]
            im = ((im.permute(1, 2, 0).numpy() + 1) * 127.5).clip(0, 255)[..., ::-1]; im = cv2.resize(im.astype(np.float32), (e, e), interpolation=cv2.INTER_AREA)
            w = cv2.GaussianBlur(cv2.dilate(m, np.ones((7, 7), np.uint8)).astype(np.float32) / 255, (0, 0), 3)[y:y + e, x:x + e, None]
            out = src.copy(); out[y:y + e, x:x + e] = (w * im + (1 - w) * src[y:y + e, x:x + e]).round().astype(np.uint8)
            cv2.imwrite(f + ".tmp.png", out); os.replace(f + ".tmp.png", f); print(ad, tur, round(time.time() - t0), flush=True)
    print("BITTI", flush=True)
