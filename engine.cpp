#include <jni.h>
#include "llama.h"
#include <vector>
#include <string>
#include <memory>
#include <mutex>
#include <sys/stat.h>
#include <stdexcept>
static std::mutex gate;
static std::unique_ptr<llama_model,decltype(&llama_model_free)> cached(nullptr,llama_model_free);
static std::string cached_path;
static struct stat identity{};
extern "C" JNIEXPORT void JNICALL
Java_dev_odstudios_aether_Main_releaseGguf(JNIEnv*,jobject){
    std::lock_guard<std::mutex> lock(gate);
    cached.reset();cached_path.clear();
}
extern "C" JNIEXPORT jstring JNICALL
Java_dev_odstudios_aether_Main_generate(JNIEnv* e,jobject app,jstring file,jbyteArray input,jint budget,jintArray usage,jfloat temperature,jfloat repeat,jint topK,jfloat topP,jint maxReply,jint threads) {
    std::lock_guard<std::mutex> lock(gate);
    static const bool ready=[](){llama_backend_init();return true;}();
    auto clazz=e->GetObjectClass(app);
    auto stream=e->GetMethodID(clazz,"piece","([B)Z");
    try {
        const char* path=e->GetStringUTFChars(file,nullptr);
        auto params=llama_model_default_params();
        params.n_gpu_layers=0;
        struct stat current{};
        bool valid=stat(path,&current)==0;
        if(!valid||cached_path!=path||current.st_ino!=identity.st_ino||current.st_dev!=identity.st_dev){
            cached.reset();cached_path.clear();
        }
        if(valid&&!cached){
            cached.reset(llama_model_load_from_file(path,params));
            if(cached){cached_path=path;identity=current;}
        }
        e->ReleaseStringUTFChars(file,path);
        auto raw=cached.get();
        if(!raw) throw std::runtime_error("Cannot open model. Choose a compatible GGUF.");
        auto vocab=llama_model_get_vocab(raw);
        std::string text(e->GetArrayLength(input),' ');
        e->GetByteArrayRegion(input,0,text.size(),(jbyte*)text.data());
        std::vector<llama_token> tokens(2048);
        int n=llama_tokenize(vocab,text.data(),text.size(),tokens.data(),2048,false,true);
        if(n<=0||n>1792) throw std::runtime_error("Context full. Clear the chat or shorten your message.");
        auto p=llama_context_default_params();
        p.n_ctx=1792+budget+32+(maxReply>0?std::min(1024,(int)maxReply):1024); p.n_batch=256; p.n_threads=p.n_threads_batch=std::max(1,(int)threads);
        std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(raw,p),llama_free);
        if(!ctx) throw std::runtime_error("Insufficient memory. Try a smaller model.");
        std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(llama_sampler_chain_init(llama_sampler_chain_default_params()),llama_sampler_free);
        // Seed the penalty with recent context, including the previous assistant reply.
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_penalties(128,repeat,0,0));
        for(int i=std::max(0,n-128);i<n;i++)llama_sampler_accept(sampler.get(),tokens[i]);
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_top_k(topK));
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_top_p(topP,1));
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_temp(temperature));
        llama_sampler_chain_add(sampler.get(),llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
        auto send=[&](const char* data,int size){
            auto a=e->NewByteArray(size);
            if(size)e->SetByteArrayRegion(a,0,size,(const jbyte*)data);
            bool more=e->CallBooleanMethod(app,stream,a);
            e->DeleteLocalRef(a);
            return more;
        };
        jint counts[3]={0,0,0};
        auto record=[&](){ e->SetIntArrayRegion(usage,0,3,counts); };
        for(int i=0;i<n;i+=256){
            if(!send("",0))return nullptr;
            if(llama_decode(ctx.get(),llama_batch_get_one(tokens.data()+i,std::min(n-i,256))))throw std::runtime_error("Prompt failed.");
            counts[0]+=std::min(256,n-i);
            record();
        }
        std::string tail;
        bool thinking=budget>0;
        int used=n;
        auto memory=llama_get_memory(ctx.get());
        while(maxReply==0||counts[1]<maxReply){
            // Preserve the prompt and discard only the oldest generated tokens.
            if(used+16>=(int)llama_n_ctx(ctx.get())){
                int drop=(used-n)/2;
                if(drop<=0||!llama_memory_can_shift(memory)||!llama_memory_seq_rm(memory,0,n,n+drop))
                    throw std::runtime_error("Model context full. This model cannot shift its context.");
                llama_memory_seq_add(memory,0,n+drop,used,-drop);
                used-=drop;
            }
            if(thinking && counts[2]>=budget){
                const std::string end="\n</think>\n\n";
                llama_token close[16];
                int m=llama_tokenize(vocab,end.data(),end.size(),close,16,false,true);
                if(m<=0||llama_decode(ctx.get(),llama_batch_get_one(close,m)))throw std::runtime_error("Cannot finish thinking");
                used+=m;
                thinking=false;
            }
            auto id=llama_sampler_sample(sampler.get(),ctx.get(),-1);
            if(llama_vocab_is_eog(vocab,id)) break;
            char b[4096];
            int len=llama_token_to_piece(vocab,id,b,sizeof b,0,true);
            if(len<0)break;
            counts[thinking?2:1]++;
            record();
            if(thinking){
                tail.append(b,len);
                if(tail.find("</think>")!=std::string::npos)thinking=false;
                if(tail.size()>32)tail.erase(0,tail.size()-32);
                if(!send("",0))break;
            }else if(!send(b,len))break;
            if(llama_decode(ctx.get(),llama_batch_get_one(&id,1)))throw std::runtime_error("Generation stopped.");
            used++;
        }
        return nullptr;
    }catch(const std::exception& ex){return e->NewStringUTF(ex.what());}
}

// Private sessions receive chunks on their own object, never on Main's chat stream.
extern "C" JNIEXPORT jstring JNICALL
Java_dev_odstudios_aether_TorInference_run(JNIEnv* e,jobject receiver,jstring file,jbyteArray input,jint threads) {
    return Java_dev_odstudios_aether_Main_generate(e,receiver,file,input,0,e->NewIntArray(3),
        0.4f,1.10f,40,0.90f,768,threads);
}
