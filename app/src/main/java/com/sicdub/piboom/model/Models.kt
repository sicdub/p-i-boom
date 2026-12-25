package com.sicdub.piboom.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class ThemeColorPreset {
    DYNAMIC,
    OCEAN_BLUE,
    FOREST_GREEN,
    WARM_AMBER,
    BERRY_PLUM,
    TEAL_SLATE
}

@Serializable
enum class BookmarkletPlacement {
    BOTTOM_BAR,
    SIDEBAR
}

@Serializable
data class Bookmarklet(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val code: String,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val iconKey: String = "bolt",
    val customBadgeText: String = "",
    val colorKey: String = "rainbow_blue",
    val customColorHex: String? = null,
    val placement: BookmarkletPlacement = BookmarkletPlacement.BOTTOM_BAR,
    val order: Int = 0
)

@Serializable
data class BookmarkletBackupBundle(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val bookmarklets: List<Bookmarklet> = emptyList()
)

@Serializable
data class Quicklink(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val url: String,
    val iconKey: String = "link",
    val order: Int = 0
)

@Serializable
data class SavedAccount(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val username: String,
    val password: String,
    val lastUsedMillis: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColorPreset: ThemeColorPreset = ThemeColorPreset.DYNAMIC,
    val adaptPiDarkBackground: Boolean = false,
    val homeUrl: String = DEFAULT_PI_HOME,
    val prefetchEnabled: Boolean = true,
    val activeAccountId: String? = null,
    val dmNotificationsEnabled: Boolean = false,
    val dmCheckIntervalMinutes: Int = 30,
    val lastNotifiedUnreadCount: Int = 0,
    val showBookmarkletLabels: Boolean = false
) {
    companion object {
        const val DEFAULT_PI_HOME = "https://ponyisland.net/"
        const val DEFAULT_PI_MESSAGES = "https://ponyisland.net/#!/?src=contact&sub=messages"
    }
}

@Serializable
data class PersistedAppState(
    val settings: AppSettings = AppSettings(),
    val bookmarklets: List<Bookmarklet> = defaultBookmarklets(),
    val quicklinks: List<Quicklink> = defaultQuicklinks()
) {
    val bottomBarBookmarklets: List<Bookmarklet>
        get() = bookmarklets
            .filter { it.placement == BookmarkletPlacement.BOTTOM_BAR }
            .sortedBy { it.order }

    val sidebarBookmarklets: List<Bookmarklet>
        get() = bookmarklets
            .filter { it.placement == BookmarkletPlacement.SIDEBAR }
            .sortedBy { it.order }

    companion object {
        const val MAX_BOTTOM_BAR_BOOKMARKLETS = 8

        fun defaultBookmarklets(): List<Bookmarklet> = listOf(
            Bookmarklet(
                id = "bm-default-cs",
                name = "CS",
                code = """function click_ok(button_container_selector,text_match,additional_functionality){$(button_container_selector+" button:contains('"+text_match+"')").trigger("click"); setTimeout(function() { if ( additional_functionality instanceof Function){additional_functionality()}$(".ui-dialog-buttonpane button").each(function(i,e){ if (e.innerHTML=="Ok"){ $(e).click() }})}, 200)} function click_through_dialogs(button_container_selector, text_match_array, additional_functionality,array_index){if(array_index==undefined){array_index=0} click_ok( button_container_selector, text_match_array[array_index], additional_functionality);if(array_index<(text_match_array.length-1)){setTimeout(function(){click_through_dialogs(button_container_selector,text_match_array,additional_functionality,(array_index+1))},5000)}}click_through_dialogs("#main_content form .actions .ui-fieldset-body",["Schedule"]);""",
                iconKey = "schedule",
                customBadgeText = "CS",
                colorKey = "rainbow_blue",
                customColorHex = "#2563EB",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 0
            ),
            Bookmarklet(
                id = "bm-default-su",
                name = "SU",
                code = """(function(){var options = document.getElementsByTagName('option');for(var i = 0; i < options.length; i++) options[i].selected = true;var signup=document.getElementById('signup');signup=signup.getElementsByTagName('button');signup[1].onclick();})();""",
                iconKey = "checklist",
                customBadgeText = "SU",
                colorKey = "rainbow_lime",
                customColorHex = "#16A34A",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 1
            ),
            Bookmarklet(
                id = "bm-default-vf",
                name = "VF",
                code = """function click_ok(button_container_selector,text_match,additional_functionality){$(button_container_selector+" button:contains('"+text_match+"')").trigger("click"); setTimeout(function() { if ( additional_functionality instanceof Function){additional_functionality()}$(".ui-dialog-buttonpane button").each(function(i,e){ if (e.innerHTML=="Ok"){ $(e).click() }})}, 200)} function click_through_dialogs(button_container_selector, text_match_array, additional_functionality,array_index){if(array_index==undefined){array_index=0} click_ok( button_container_selector, text_match_array[array_index], additional_functionality);if(array_index<(text_match_array.length-1)){setTimeout(function(){click_through_dialogs(button_container_selector,text_match_array,additional_functionality,(array_index+1))},200)}}click_through_dialogs("#main_content form .actions .ui-fieldset-body",["Mass Vet","Mass Feed"]);""",
                iconKey = "favorite",
                customBadgeText = "VF",
                colorKey = "rainbow_red",
                customColorHex = "#EF233C",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 2
            ),
            Bookmarklet(
                id = "bm-default-ap",
                name = "AP",
                code = """(function(){function callback(){(function(${'$'}){var jQuery=${'$'};${'$'}('img.pny').each(function() {
  src = ${'$'}(this).attr('src');
  ${'$'}(this).attr('src', src + '&state=adult');
});})(jQuery.noConflict(true))}var s=document.createElement("script");s.src="https://ajax.googleapis.com/ajax/libs/jquery/3.2.1/jquery.min.js";if(s.addEventListener){s.addEventListener("load",callback,false)}else if(s.readyState){s.onreadystatechange=callback}document.body.appendChild(s);})()""",
                iconKey = "visibility",
                customBadgeText = "AP",
                colorKey = "rainbow_violet",
                customColorHex = "#7C3AED",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 3
            ),
            Bookmarklet(
                id = "bm-default-pa",
                name = "PA",
                code = """(function(){function waitExists(selector,timeoutS=5000){
const promiseWithTimeout=(promise,timeOutS)=>{
let timeoutId;
const timeoutPromise=new Promise((_,reject)=>{
timeoutId=setTimeout(()=>{
reject(new Error('Request timed out'));
},timeOutS);
});
return Promise.race([promise,timeoutPromise]);
};
return promiseWithTimeout(new Promise(resolve=>{
if(${'$'}(selector).length>0){
return resolve(${'$'}(selector));
}
const observer=new MutationObserver(mutations=>{
if (${'$'}(selector).length>0){
resolve(${'$'}(selector));
observer.disconnect();
}
});
observer.observe(document.body,{
childList:true,
subtree:true
});
}),timeoutS);
}
async function switchToPrevAccount(){
ui_action_secLoad('global','header','picker');
await waitExists('#picker a');
var curAcocuntId=${'$'}('#acc-picker a').attr('href').match(/usr=([0-9]+)/)[1];
var accountIds=${'$'}('#picker a').map(function(){return this.getAttribute('onclick').match(/(?<=Account=)([0-9]+)/)[1]}).toArray();
var prvIndex=accountIds.indexOf(curAcocuntId)-1;
prvIndex=(prvIndex<0)?accountIds.length + prvIndex:prvIndex;
ui_action_cmdExec('account_switch',`Account=${'$'}{accountIds[prvIndex]}`,self.form,function(){
ui_action_load()
});
}
switchToPrevAccount()})()""",
                iconKey = "pets",
                customBadgeText = "PA",
                colorKey = "rainbow_orange",
                customColorHex = "#FF6B00",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 4
            ),
            Bookmarklet(
                id = "bm-default-na",
                name = "NA",
                code = """(function(){function waitExists(selector, timeoutS = 5000) {
    const promiseWithTimeout = (promise, timeOutS) => {
        let timeoutId;
        const timeoutPromise = new Promise((_, reject) => {
            timeoutId = setTimeout(() => {
                reject(new Error('Request timed out'));
            }, timeOutS);
        });
        return Promise.race([promise, timeoutPromise]);
    };

    return promiseWithTimeout(new Promise(resolve => {
        if (${'$'}(selector).length > 0) {
            return resolve(${'$'}(selector));
        }

        const observer = new MutationObserver(mutations => {
            if (${'$'}(selector).length > 0) {
                resolve(${'$'}(selector));
                observer.disconnect();
            }
        });

        observer.observe(document.body, {
            childList: true,
            subtree: true
        });
    }), timeoutS);
}
async function switchToNextAccount() {
	ui_action_secLoad('global', 'header', 'picker');
	await waitExists('#picker a');
	var curAcocuntId = ${'$'}('#acc-picker a').attr('href').match(/usr=([0-9]+)/)[1];
	var accountIds = ${'$'}('#picker a').map(function(){return this.getAttribute('onclick').match(/(?<=Account=)([0-9]+)/)[1]}).toArray();
	var nxtIndex = accountIds.indexOf(curAcocuntId) + 1;
	nxtIndex = (nxtIndex >= accountIds.length) ? 0 : nxtIndex;
	ui_action_cmdExec('account_switch', `Account=${'$'}{accountIds[nxtIndex]}`, self.form, function() {
	    ui_action_load()
	});
}
switchToNextAccount()})()""",
                iconKey = "bolt",
                customBadgeText = "NA",
                colorKey = "rainbow_cyan",
                customColorHex = "#00B4D8",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 5
            ),
            Bookmarklet(
                id = "bm-default-pm",
                name = "PM",
                code = """(function(){const M='https://ponyisland.net/#!/?src=store&sub=pony_market',IB=0,LVL=350,ADULT_DAYS=20;const id=()=>${'$'}('#overview .attr:contains("PonyID") + .value').text().trim()||(${'$'}('img.pny').attr('src')||'').match(/pony\/([0-9]+)\?/)?.[1];const lvlOk=()=>Number(${'$'}('#profile .level .value').text().replace(/[^\d.]/g,''))<LVL;function isAdult(){const el=${'$'}('#overview .attr:contains("Birthdate") + .value p');if(!el.length)return false;const ageTitle=(el.attr('title')||'').trim().toLowerCase();if(ageTitle){if(ageTitle.includes('year')||ageTitle.includes('month'))return true;if(ageTitle.includes('hour')||ageTitle.includes('min')||ageTitle.includes('sec'))return false;const w=ageTitle.match(/(\d+)\s*week/);if(w)return Number(w[1])*7>=ADULT_DAYS;const d=ageTitle.match(/(\d+)\s*day/);if(d)return Number(d[1])>=ADULT_DAYS}const iso=el.text().trim();if(/^\d{4}-\d{2}-\d{2}${'$'}/.test(iso)){const born=Date.parse(iso+'T23:59:59Z');if(!isNaN(born))return(Date.now()-born)/86400000>=ADULT_DAYS}return false}function ibOk(p){return new Promise(r=>{${'$'}.ajax({url:'?src=ponies&sub=profile&sec=pedigree&usr=0&pny='+p,cache:false,jsonp:'!',dataType:'jsonp',success:function(d){const o=${'$'}(d.output).ui_render(),v=parseFloat(o.find('.attr:contains("Inbreeding") + .value').text().replace('%','').trim());r(!isNaN(v)&&v<=IB)},error:function(){r(false)}})})}async function main(){const p=id();if(!p||!isAdult()||${'$'}('#profile .maxed li').length!==0||!lvlOk()){window.location.href=M;return}if(await ibOk(p)&&${'$'}('button:has(span:contains("Buy"))').length>0){const pg=(${'$'}('#overview .attr:contains("For Trade") + .value .pg').text()||${'$'}('#main_content .pg').text()).replaceAll(',','').trim();ui_action_cmdExec('pony_buy','PonyID='+p+'&PonyGold='+pg,null,function(){window.location.href=M})}else{window.location.href=M}}main()})();""",
                iconKey = "store",
                customBadgeText = "PM",
                colorKey = "rainbow_magenta",
                customColorHex = "#EC4899",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 6
            )
        )

        fun defaultQuicklinks(): List<Quicklink> = listOf(
            Quicklink(
                id = "ql-home",
                label = "Home",
                url = "https://ponyisland.net/",
                iconKey = "home",
                order = 0
            ),
            Quicklink(
                id = "ql-user",
                label = "User",
                url = "https://ponyisland.net/#!/?src=user&sub=presentation",
                iconKey = "palette",
                order = 1
            ),
            Quicklink(
                id = "ql-stable",
                label = "Stable",
                url = "https://ponyisland.net/#!/?src=ponies&sub=stables",
                iconKey = "pets",
                order = 2
            ),
            Quicklink(
                id = "ql-newborns",
                label = "Newborns",
                url = "https://ponyisland.net/#!/?src=main&sub=newborns",
                iconKey = "sparkle",
                order = 3
            ),
            Quicklink(
                id = "ql-messages",
                label = "Messages",
                url = "https://ponyisland.net/#!/?src=contact&sub=messages",
                iconKey = "mail",
                order = 4
            ),
            Quicklink(
                id = "ql-quests",
                label = "Quests",
                url = "https://ponyisland.net/#!/?src=quests",
                iconKey = "star",
                order = 5
            ),
            Quicklink(
                id = "ql-contests",
                label = "Contests",
                url = "https://ponyisland.net/#!/?src=contests&sub=contests",
                iconKey = "trophy",
                order = 6
            ),
            Quicklink(
                id = "ql-forums",
                label = "Forums",
                url = "https://ponyisland.net/#!/?src=community&sub=forums",
                iconKey = "forum",
                order = 7
            ),
            Quicklink(
                id = "ql-market",
                label = "Market",
                url = "https://ponyisland.net/#!/?src=store&sub=items",
                iconKey = "store",
                order = 8
            ),
            Quicklink(
                id = "ql-pony-market",
                label = "Pony Market",
                url = "https://ponyisland.net/#!/?src=store&sub=pony_market",
                iconKey = "pets",
                order = 9
            ),
            Quicklink(
                id = "ql-auctions",
                label = "Auctions",
                url = "https://ponyisland.net/#!/?src=auctions&sub=auctions",
                iconKey = "savings",
                order = 10
            )
        )
    }
}
