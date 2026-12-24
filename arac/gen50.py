import torch,time,os,shutil
from diffusers import StableDiffusionXLPipeline,DPMSolverMultistepScheduler
from bolumler import B,TOHUM
torch.set_num_threads(4)
STYLE=", highly detailed realistic digital painting, crisp clean edges, clearly separated shapes, rich harmonious colors, soft cinematic light, sharp focus, masterpiece"
NEG="text, letters, watermark, signature, logo, blurry, noise, grain, low quality, deformed, extra limbs, extra fingers, bad anatomy, frame, border, cropped, nudity"
p=StableDiffusionXLPipeline.from_pretrained("./sdxl",local_files_only=True,torch_dtype=torch.bfloat16)
p.scheduler=DPMSolverMultistepScheduler.from_config(p.scheduler.config,use_karras_sigmas=True,algorithm_type="dpmsolver++")
p.unet.to(memory_format=torch.channels_last); p.vae.to(torch.float32); p.vae.config.force_upcast=False; p.vae.enable_tiling()
p.set_progress_bar_config(disable=True)
N=22; CUT=12                       # son adımlarda negatif istem hesaplanmaz: ~%35 hızlı
def cb(pipe,i,t,kw):
    if i==CUT:
        pipe._guidance_scale=0.0
        for k in("prompt_embeds","add_text_embeds","add_time_ids"): kw[k]=kw[k].chunk(2)[-1]
    return kw
for i,b in enumerate(B,1):
    f=f"art/B{i:02d}.png"
    if os.path.exists(f): continue
    if b[1] is None: shutil.copy(f"art/{b[2]}.png",f); continue
    t=time.time(); seed=TOHUM.get(i,1000+i)
    lat=p(b[1]+STYLE,negative_prompt=NEG,width=832,height=1216,num_inference_steps=N,guidance_scale=6.5,generator=torch.Generator().manual_seed(seed),output_type="latent",
          callback_on_step_end=cb,callback_on_step_end_tensor_inputs=["latents","prompt_embeds","add_text_embeds","add_time_ids"]).images
    with torch.no_grad(): im=p.vae.decode(lat.float()/p.vae.config.scaling_factor).sample
    p.image_processor.postprocess(im)[0].save("art/tmp.png"); os.replace("art/tmp.png",f); print(i,b[0],round(time.time()-t),flush=True)
print("BITTI",flush=True)
